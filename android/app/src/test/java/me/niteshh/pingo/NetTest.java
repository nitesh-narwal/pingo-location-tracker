package me.niteshh.pingo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class NetTest {

    private static String ok(String input) {
        String[] error = new String[1];
        String origin = Net.normalize(input, error);
        assertNotNull(input + " -> " + error[0], origin);
        return origin;
    }

    private static String refused(String input) {
        String[] error = new String[1];
        assertNull(input, Net.normalize(input, error));
        assertNotNull(error[0]);
        return error[0];
    }

    @Test
    public void aServerOnTheHomeNetworkMayUsePlainHttp() {
        assertEquals("http://192.168.1.20:8080", ok("192.168.1.20:8080"));
        assertEquals("http://10.0.2.2:18080", ok("http://10.0.2.2:18080/"));
        assertEquals("http://172.16.0.5", ok("172.16.0.5"));
        assertEquals("http://localhost:8080", ok("localhost:8080"));
        assertEquals("http://pingo.local", ok("pingo.local"));
        assertEquals("http://nas", ok("nas"));
        assertEquals("http://[::1]:8080", ok("[::1]:8080"));
    }

    @Test
    public void anythingElseGetsHttps() {
        assertEquals("https://pingo.example.com", ok("pingo.example.com"));
        assertEquals("https://pingo.example.com", ok("HTTPS://Pingo.Example.COM/some/path?x=1"));
        assertEquals("https://example.com:8443", ok("example.com:8443"));
        assertEquals("https://172.32.0.1", ok("172.32.0.1"));
        assertEquals("https://10.example.com", ok("10.example.com"));
    }

    @Test
    public void plainHttpToThePublicInternetIsRefused() {
        assertTrue(refused("http://pingo.example.com").contains("https"));
        assertTrue(refused("http://8.8.8.8").contains("https"));
    }

    @Test
    public void nonsenseIsRefusedWithAReason() {
        assertTrue(refused("").length() > 0);
        assertTrue(refused("   ").length() > 0);
        refused("ftp://example.com");
        refused("my server");
        refused("https://");
        refused("javascript:alert(1)");
    }

    @Test
    public void privateHostRanges() {
        assertTrue(Net.isPrivateHost("127.0.0.1"));
        assertTrue(Net.isPrivateHost("169.254.10.1"));
        assertTrue(Net.isPrivateHost("192.168.0.1"));
        assertTrue(Net.isPrivateHost("172.31.255.255"));
        assertTrue(Net.isPrivateHost("fd12:3456::1"));
        assertFalse(Net.isPrivateHost("172.15.0.1"));
        assertFalse(Net.isPrivateHost("192.169.0.1"));
        assertFalse(Net.isPrivateHost("256.1.1.1"));
        assertFalse(Net.isPrivateHost("example.com"));
        assertFalse(Net.isPrivateHost("2001:db8::1"));
    }
}
