package com.example.savings.config;

import org.kie.api.KieServices;
import org.kie.api.builder.KieBuilder;
import org.kie.api.builder.KieFileSystem;
import org.kie.api.builder.Message;
import org.kie.api.runtime.KieContainer;
import org.kie.internal.io.ResourceFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Compiles rules/loan-eligibility.drl into an executable KieContainer, once,
 * at startup -- purely programmatic (KieServices/KieFileSystem/KieBuilder),
 * no Spring-XML kmodule config needed.
 *
 * A fresh KieSession is created PER REQUEST from this shared container (see
 * LoanEligibilityService) rather than reusing one long-lived session, since
 * KieSessions accumulate inserted facts across their lifetime and are not
 * meant to be shared across concurrent, unrelated evaluations.
 */
@Configuration
public class DroolsConfig {

    private static final String RULES_PATH = "rules/loan-eligibility.drl";

    @Bean
    public KieContainer kieContainer() {
        KieServices kieServices = KieServices.Factory.get();

        KieFileSystem kieFileSystem = kieServices.newKieFileSystem();
        kieFileSystem.write(ResourceFactory.newClassPathResource(RULES_PATH));

        KieBuilder kieBuilder = kieServices.newKieBuilder(kieFileSystem);
        kieBuilder.buildAll();

        if (kieBuilder.getResults().hasMessages(Message.Level.ERROR)) {
            throw new IllegalStateException(
                    "Drools rule compilation failed:\n" + kieBuilder.getResults().toString());
        }

        return kieServices.newKieContainer(kieServices.getRepository().getDefaultReleaseId());
    }
}
