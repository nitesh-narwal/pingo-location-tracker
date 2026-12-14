#!/usr/bin/env python3
"""End-to-end API smoke test (standard library only).

    python3 scripts/smoke_test.py                       # http://localhost:8080
    python3 scripts/smoke_test.py https://your.domain   # your server

Creates one throwaway account (smoke-<random>@example.com) and deletes it, with
everything it created, at the end.
Sign-in and password checks are rate limited (5 a minute), so the run pauses
until the next minute when it hits the limit; set AUTH_RATE_LIMIT on a test
server to skip the waiting.
"""
import datetime
import json
import re
import sys
import time
import urllib.error
import urllib.request
import uuid

BASE = (sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080").rstrip("/")
API = BASE + "/api/v1"
failures = []


def call(method, path, body=None, token=None, headers=None, raw=None, retries=3):
    req = urllib.request.Request(path if path.startswith("http") else API + path, method=method)
    data = raw
    if body is not None:
        data = json.dumps(body).encode()
    if data is not None:
        req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    for key, value in (headers or {}).items():
        req.add_header(key, value)
    try:
        with urllib.request.urlopen(req, data=data, timeout=30) as res:
            status, text, head = res.status, res.read().decode(), res.headers
    except urllib.error.HTTPError as err:
        status, text, head = err.code, err.read().decode(), err.headers
    if status == 429 and retries:
        wait = 61 - (time.time() % 60)
        print("  (rate limited, waiting %d s)" % wait)
        time.sleep(wait)
        return call(method, path, body, token, headers, raw, retries - 1)
    try:
        parsed = json.loads(text) if text else None
    except ValueError:
        parsed = text
    return status, parsed, head


def check(name, ok, detail=""):
    print(("PASS " if ok else "FAIL ") + name + ("" if ok else "  -> " + str(detail)[:200]))
    if not ok:
        failures.append(name)
    return ok


def cookies(head):
    jar = {}
    for line in head.get_all("Set-Cookie") or []:
        match = re.match(r"([^=]+)=([^;]*)", line)
        if match:
            jar[match.group(1)] = match.group(2)
    return jar


def cookie_headers(jar):
    return {"Cookie": "; ".join(f"{k}={v}" for k, v in jar.items()),
            "X-CSRF-Token": jar.get("csrfToken", "")}


s, b, _ = call("GET", BASE + "/actuator/health")
check("health", s == 200 and b.get("status") == "UP", (s, b))

email = f"smoke-{uuid.uuid4().hex[:10]}@example.com"
password = uuid.uuid4().hex
s, b, _ = call("POST", "/auth/register", {"email": email, "password": password, "fullName": "Smoke Test"})
check("register", s == 201, (s, b))
s, b, head = call("POST", "/auth/login", {"email": email, "password": password})
check("login", s == 200 and "accessToken" in (b or {}), (s, b))
if s != 200:
    sys.exit("cannot continue without a login")
token, first_jar = b["accessToken"], cookies(head)

csrf_line = [c for c in head.get_all("Set-Cookie") if c.startswith("csrfToken=")]
check("csrf cookie readable by web page (Path=/)",
      bool(csrf_line) and re.search(r"Path=/(;|$)", csrf_line[0]) is not None, csrf_line)

s, b, _ = call("GET", "/users/me", token=token)
check("users/me", s == 200 and b["email"] == email, (s, b))

home = {"latitude": 28.6139, "longitude": 77.2090}
far = {"latitude": 28.7000, "longitude": 77.3000}
s, b, _ = call("POST", "/reminders", {"title": "Groceries", "radiusMeters": 150,
                                      "items": ["milk", "eggs"], **home}, token)
check("create reminder", s == 201, (s, b))
rid = (b or {}).get("id")

s, b, _ = call("GET", "/reminders", token=token)
check("list reminders", s == 200 and len(b["content"]) == 1 and len(b["content"][0]["items"]) == 2, (s, b))
s, b, _ = call("GET", "/reminders", token=token)
check("list reminders again", s == 200, (s, b))
s, b, _ = call("GET", f"/reminders/{rid}", token=token)
check("get reminder", s == 200 and len(b["items"]) == 2, (s, b))
s, b, _ = call("PUT", f"/reminders/{rid}", {"title": "Groceries run", "radiusMeters": 200, **home}, token)
check("update reminder", s == 200 and b["title"] == "Groceries run", (s, b))
s, b, _ = call("PATCH", f"/reminders/{rid}/toggle", token=token)
check("toggle off", s == 200 and b["enabled"] is False, (s, b))
s, b, _ = call("PATCH", f"/reminders/{rid}/toggle", token=token)
check("toggle on", s == 200 and b["enabled"] is True, (s, b))

s, b, _ = call("POST", f"/reminders/{rid}/items", {"content": "bread"}, token)
check("add item (returns id)", s == 201 and b.get("id"), (s, b))
item = (b or {}).get("id")
s, b, _ = call("PUT", f"/reminders/{rid}/items/{item}", {"done": True}, token)
check("tick item", s == 200 and b["done"] is True, (s, b))

s, b, _ = call("POST", "/geofence/check", home, token)
check("geofence fires on arrival", s == 200 and len(b) == 1, (s, b))
check("ticked items left out of alert", s == 200 and b and "bread" not in b[0]["items"], b)
s, b, _ = call("POST", "/geofence/check", home, token)
check("geofence quiet while still there", s == 200 and b == [], (s, b))

s, b, _ = call("DELETE", f"/reminders/{rid}/items/{item}", token=token)
check("delete item", s == 204, (s, b))

device = {"platform": "WEB", "pushToken": "smoke-token-" + uuid.uuid4().hex, "pushProvider": "WEB_PUSH"}
s, first, _ = call("POST", "/devices", device, token)
check("register device", s == 201, (s, first))
s, second, _ = call("POST", "/devices", device, token)
check("re-register same device does not duplicate",
      s == 201 and first and second.get("id") == first.get("id"), (s, second))
if first and first.get("id"):
    s, b, _ = call("DELETE", f"/devices/{first['id']}", token=token)
    check("unregister device", s == 204, (s, b))

s, b, _ = call("GET", "/notifications", token=token)
check("notification history", s == 200, (s, b))
# A blank query is answered without asking any outside service.
s, b, _ = call("GET", "/locations/search?q=%20", token=token)
check("location search endpoint", s == 200 and b == [], (s, b))

s, b, _ = call("POST", "/reminders", token=token, raw=b"{not json")
check("bad JSON gives 400", s == 400, (s, b))
s, b, _ = call("GET", "/reminders/not-a-uuid", token=token)
check("bad id gives 400", s == 400, (s, b))
s, b, _ = call("GET", "/nope", token=token)
check("unknown route gives 404", s == 404, (s, b))
s, b, _ = call("GET", "/reminders")
check("no token gives 401", s == 401, (s, b))

s, b, _ = call("DELETE", f"/reminders/{rid}", token=token)
check("delete reminder", s == 204, (s, b))
s, b, _ = call("GET", f"/reminders/{rid}", token=token)
check("deleted reminder gone", s == 404, (s, b))


# --- alert rules -----------------------------------------------------------
edge = {"latitude": home["latitude"] + 0.00105, "longitude": home["longitude"]}  # ~117 m


def make(title, **extra):
    s, b, _ = call("POST", "/reminders", {"title": title, "radiusMeters": 100, **home, **extra}, token)
    if s != 201:
        check("create " + title, False, (s, b))
    return (b or {}).get("id")


def ping(where, **extra):
    s, b, _ = call("POST", "/geofence/check", {**where, **extra}, token)
    return b if s == 200 else [{"title": "HTTP %s %s" % (s, b)}]


def drop(*ids):
    for one in ids:
        call("DELETE", f"/reminders/{one}", token=token)


ping(far)
leave = make("Took your keys?", triggerOn="LEAVE", items=["keys", "wallet"])
check("leave reminder: quiet while there", ping(home) == [])
check("leave reminder: ignores GPS jitter at the edge", ping(edge) == [])
alerts = ping(far)
check("leave reminder: alerts on leaving",
      len(alerts) == 1 and alerts[0]["triggerOn"] == "LEAVE" and alerts[0]["items"] == ["keys", "wallet"], alerts)
check("leave reminder: only once", ping(far) == [])
drop(leave)

arrive = make("Water plants")
check("arrive reminder: alerts", len(ping(home)) == 1)
ping(far)
check("arrive reminder: quick return stays quiet (cooldown)", ping(home) == [])
call("PATCH", f"/reminders/{arrive}/toggle", token=token)
call("PATCH", f"/reminders/{arrive}/toggle", token=token)
check("switching off and on re-arms it", len(ping(home)) == 1)
drop(arrive)

once = make("Collect parcel", oneTime=True)
check("one-time reminder: alerts", len(ping(home)) == 1)
s, b, _ = call("GET", f"/reminders/{once}", token=token)
check("one-time reminder: switched itself off", s == 200 and b["enabled"] is False, (s, b))
drop(once)

now = datetime.datetime.now(datetime.timezone.utc)


def clock(hours):
    return (now + datetime.timedelta(hours=hours)).strftime("%H:%M")


later = make("Evening only", activeFrom=clock(2), activeUntil=clock(3))
check("outside time window: quiet", ping(home, timeZone="UTC") == [])
s, b, _ = call("PUT", f"/reminders/{later}", {"title": "Evening only", "radiusMeters": 100,
                                              "activeFrom": clock(-1), "activeUntil": clock(1), **home}, token)
check("time window round-trips as HH:mm", s == 200 and b["activeFrom"] == clock(-1), (s, b))
check("inside time window: alerts", len(ping(home, timeZone="UTC")) == 1)
drop(later)

tomorrow = (now + datetime.timedelta(days=1)).strftime("%A").upper()
other_day = make("Not today", activeDays=[tomorrow])
check("inactive weekday: quiet", ping(home, timeZone="UTC") == [])
drop(other_day)

s, b, _ = call("POST", "/reminders", {"title": "x", "radiusMeters": 100, "activeFrom": "10:00", **home}, token)
check("half a time window gives 400", s == 400, (s, b))
full = make("Big list", items=[str(n) for n in range(50)])
s, b, _ = call("POST", f"/reminders/{full}/items", {"content": "51st"}, token)
check("51st item gives 400", s == 400, (s, b))
drop(full)
s, b, _ = call("GET", "/reminders?sort=bogus", token=token)
check("unknown sort field gives 400", s == 400, (s, b))

# --- alert style and public config -----------------------------------------
s, b, _ = call("GET", "/config")
check("public config", s == 200 and isinstance(b.get("registrationOpen"), bool) and "addressSearch" in b, (s, b))
s, b, head = call("GET", BASE + "/")
policy = head.get("Content-Security-Policy", "") if head else ""
check("web app is served with a content security policy", s == 200 and "script-src 'self'" in policy, (s, policy))

styled = make("Wake me up", alarm=True, quiet=True)
s, b, _ = call("GET", f"/reminders/{styled}", token=token)
check("alarm and quiet are stored", s == 200 and b["alarm"] is True and b["quiet"] is True, (s, b))
plain = make("Plain")
s, b, _ = call("GET", f"/reminders/{plain}", token=token)
check("alarm and quiet default to off", s == 200 and b["alarm"] is False and b["quiet"] is False, (s, b))
drop(plain)
alerts = ping(home)
check("alarm flag comes back with the alert", len(alerts) == 1 and alerts[0].get("alarm") is True, alerts)
s, b, _ = call("PUT", f"/reminders/{styled}", {"title": "Wake me up", "radiusMeters": 100, **home}, token)
check("alarm and quiet switch off when left out", s == 200 and b["alarm"] is False and b["quiet"] is False, (s, b))
drop(styled)

print("\n%d failed" % len(failures))

# Token rotation and theft detection (kept last: it ends the session).
s, b, head = call("POST", "/auth/refresh", headers=cookie_headers(first_jar))
check("refresh", s == 200, (s, b))
second_jar = cookies(head)
s, b, _ = call("POST", "/auth/refresh", headers=cookie_headers(first_jar))
check("replayed old refresh token rejected", s == 401, (s, b))
s, b, _ = call("POST", "/auth/refresh", headers=cookie_headers(second_jar))
check("replay revokes the newer token too", s == 401, (s, b))

s, b, head = call("POST", "/auth/login", {"email": email, "password": password})
jar = cookies(head)
s, b, _ = call("POST", "/auth/logout", headers={"Cookie": cookie_headers(jar)["Cookie"]})
check("logout without CSRF header refused", s == 401, (s, b))
s, b, _ = call("POST", "/auth/logout", headers=cookie_headers(jar))
check("logout works without an access token", s == 204, (s, b))
s, b, _ = call("POST", "/auth/refresh", headers=cookie_headers(jar))
check("session is over after logout", s == 401, (s, b))

# --- password change and account deletion (last: they end sessions) --------
s, b, head = call("POST", "/auth/login", {"email": email, "password": password})
tok, jar = b["accessToken"], cookies(head)
s, b, head2 = call("POST", "/auth/login", {"email": email, "password": password})
other_jar = cookies(head2)

fresh = "another-battery-staple"
s, b, _ = call("PUT", "/users/me/password", {"currentPassword": "not-my-password", "newPassword": fresh}, tok)
check("password change needs the current password", s == 403 and b.get("error") == "WRONG_PASSWORD", (s, b))
s, b, _ = call("PUT", "/users/me/password", {"currentPassword": password, "newPassword": "short"}, tok)
check("too short a new password gives 400", s == 400, (s, b))
s, b, head = call("PUT", "/users/me/password", {"currentPassword": password, "newPassword": fresh}, tok)
check("password change returns a new session", s == 200 and "accessToken" in (b or {}) and "refreshToken" in cookies(head), (s, b))
kept_jar = cookies(head)
s, b, _ = call("POST", "/auth/refresh", headers=cookie_headers(other_jar))
check("password change ends the other sessions", s == 401 and b.get("error") == "INVALID_REFRESH_TOKEN", (s, b))
s, b, _ = call("POST", "/auth/refresh", headers=cookie_headers(kept_jar))
check("the new session keeps working", s == 200, (s, b))
s, b, _ = call("POST", "/auth/login", {"email": email, "password": password})
check("old password no longer signs in", s == 401, (s, b))
s, b, head = call("POST", "/auth/login", {"email": email, "password": fresh})
check("new password signs in", s == 200, (s, b))
tok = b["accessToken"]

keep = make("Goes with the account", items=["a"])
s, b, _ = call("DELETE", "/users/me", {"password": "not-my-password"}, tok)
check("account deletion needs the password", s == 403, (s, b))
s, b, head = call("DELETE", "/users/me", {"password": fresh}, tok)
check("account deletion", s == 204, (s, b))
s, b, _ = call("POST", "/auth/login", {"email": email, "password": fresh})
check("deleted account cannot sign in", s == 401, (s, b))
s, b, _ = call("GET", f"/reminders/{keep}", token=tok)
check("deleted account's data is gone", s in (401, 404), (s, b))

print("\nTOTAL FAILED: %d" % len(failures))
sys.exit(1 if failures else 0)
