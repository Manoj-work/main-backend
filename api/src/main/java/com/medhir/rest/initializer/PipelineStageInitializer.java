package com.medhir.rest.initializer;

import com.medhir.rest.service.sales.PipelineStageService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class PipelineStageInitializer implements CommandLineRunner {

    private final PipelineStageService pipelineStageService;

    public PipelineStageInitializer(PipelineStageService pipelineStageService) {
        this.pipelineStageService = pipelineStageService;
    }

    @Override
    public void run(String... args) {
        pipelineStageService.initializeDefaultStages("SYSTEM");
        System.out.println("Pipeline default stages initialized (if required).");
    }
}
