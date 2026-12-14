package me.niteshh.locationtracker;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

/**
 * Verifies the module boundaries described in pingo-architecture.md Section 3
 * at build time: a module may not reach into another module's internal
 * package, only its exposed @NamedInterface (e.g. reminder.api, device.api)
 * or published domain events. This is the "compile-time enforced module
 * boundaries" claim from Section 5.3 -- if this test fails, the boundary was
 * violated somewhere in main code.
 */
class ModularityTests {

    private static final ApplicationModules MODULES = ApplicationModules.of(LocationTrackerApplication.class);

    @Test
    void moduleBoundariesAreRespected() {
        MODULES.verify();
    }

    @Test
    void writeModuleDocumentation() {
        new Documenter(MODULES).writeDocumentation();
    }
}
