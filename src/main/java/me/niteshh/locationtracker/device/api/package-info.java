/**
 * The only part of the Device module visible to other modules (Notification
 * reads active devices for a user to fan out a push -- Section 3, "Depends
 * On: Device & Sync"). Everything else under {@code device.*} is internal.
 */
@org.springframework.modulith.NamedInterface("api")
package me.niteshh.locationtracker.device.api;
