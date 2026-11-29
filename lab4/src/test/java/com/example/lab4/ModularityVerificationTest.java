package com.example.lab4;

import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModularityVerificationTest {

    @Test
    void verifiesModulesAndGeneratesDocumentation() {
        var modules = ApplicationModules.of(Lab4Application.class);
        assertEquals(java.util.Set.of("accounts", "routing", "optimization"),
                modules.stream().map(module -> module.getIdentifier().toString())
                        .collect(java.util.stream.Collectors.toSet()));
        modules.verify();
        new Documenter(modules).writeModulesAsPlantUml().writeModuleCanvases();
    }

    @Test
    void detectsOptimizationBypassingTheScenarioNamedInterface() {
        var productionClasses = new ImportOption.DoNotIncludeTests();
        ImportOption withViolation = location -> productionClasses.includes(location)
                || location.contains("ForbiddenScenarioRepositoryAccess.class");
        var violations = ApplicationModules.of(Lab4Application.class, withViolation).detectViolations();
        assertTrue(violations.getMessages().stream().anyMatch(message ->
                message.contains("ForbiddenScenarioRepositoryAccess") && message.contains("ScenarioRepository")),
                violations::getMessage);
    }
}
