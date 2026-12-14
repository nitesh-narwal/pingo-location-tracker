/**
 * Shared Kernel: base entities (audit fields, soft delete), global exception
 * types, security/JWT plumbing, and validation utilities used by every other
 * module. Marked OPEN so all other application modules may depend on it
 * freely -- per pingo-architecture.md Section 3, this is the one module with
 * no enforced boundary, by design.
 */
@org.springframework.modulith.ApplicationModule(type = org.springframework.modulith.ApplicationModule.Type.OPEN)
package me.niteshh.locationtracker.shared;
