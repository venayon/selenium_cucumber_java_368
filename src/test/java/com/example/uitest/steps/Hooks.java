package com.example.uitest.steps;

import io.cucumber.java.*;

public class Hooks {

    private long startTime;

    @Before
    public void beforeScenario(Scenario scenario) {
        startTime = System.currentTimeMillis();
        System.out.println("Starting Scenario: " + scenario.getName());
    }

    @After
    public void afterScenario(Scenario scenario) {
        long duration = System.currentTimeMillis() - startTime;
        System.out.println("Finished Scenario: " + scenario.getName());
        System.out.println("Duration: " + duration + " ms");
    }
}
