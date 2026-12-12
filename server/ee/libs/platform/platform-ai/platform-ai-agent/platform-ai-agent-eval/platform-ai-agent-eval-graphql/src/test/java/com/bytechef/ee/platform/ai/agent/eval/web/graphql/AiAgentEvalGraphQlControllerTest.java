/*
 * Copyright 2025 ByteChef
 *
 * Licensed under the ByteChef Enterprise license (the "Enterprise License");
 * you may not use this file except in compliance with the Enterprise License.
 */

package com.bytechef.ee.platform.ai.agent.eval.web.graphql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bytechef.ee.platform.ai.agent.eval.constant.AiAgentJudgeType;
import com.bytechef.ee.platform.ai.agent.eval.domain.AiAgentEvalTest;
import com.bytechef.ee.platform.ai.agent.eval.dto.AiAgentJudgeInputDTO;
import com.bytechef.ee.platform.ai.agent.eval.facade.AiAgentEvalFacade;
import com.bytechef.ee.platform.ai.agent.eval.service.AiAgentEvalResultService;
import com.bytechef.ee.platform.ai.agent.eval.service.AiAgentEvalScenarioService;
import com.bytechef.ee.platform.ai.agent.eval.service.AiAgentJudgeVerdictService;
import com.bytechef.ee.platform.ai.agent.eval.service.AiAgentScenarioJudgeService;
import com.bytechef.ee.platform.ai.agent.eval.service.AiAgentScenarioToolSimulationService;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.AccessDeniedException;

/**
 * @version ee
 *
 * @author Ivica Cardic
 */
class AiAgentEvalGraphQlControllerTest {

    private static final String WORKFLOW_ID = "workflow1";

    private final AiAgentEvalFacade aiAgentEvalFacade = mock(AiAgentEvalFacade.class);

    private AiAgentEvalGraphQlController aiAgentEvalGraphQlController;

    @BeforeEach
    void setUp() {
        aiAgentEvalGraphQlController = new AiAgentEvalGraphQlController(
            aiAgentEvalFacade, mock(AiAgentEvalResultService.class), mock(AiAgentEvalScenarioService.class),
            mock(AiAgentJudgeVerdictService.class), mock(AiAgentScenarioJudgeService.class),
            mock(AiAgentScenarioToolSimulationService.class));
    }

    @Test
    void testAnIdOnlyMutationPassesTheIdToTheFacade() {
        aiAgentEvalGraphQlController.deleteAiAgentEvalTest(5L);

        verify(aiAgentEvalFacade).deleteTest(5L);
    }

    @Test
    void testADeniedFacadeCallIsNotSwallowed() {
        doThrow(new AccessDeniedException("Access Denied")).when(aiAgentEvalFacade)
            .cancelRun(9L);

        assertThatThrownBy(() -> aiAgentEvalGraphQlController.cancelAiAgentEvalRun(9L))
            .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void testAMissingTestReadsAsNull() {
        when(aiAgentEvalFacade.fetchTest(5L)).thenReturn(Optional.empty());

        assertThat(aiAgentEvalGraphQlController.aiAgentEvalTest(5L)).isNull();
    }

    @Test
    void testATestIsReadThroughTheFacade() {
        AiAgentEvalTest aiAgentEvalTest = new AiAgentEvalTest();

        when(aiAgentEvalFacade.fetchTest(5L)).thenReturn(Optional.of(aiAgentEvalTest));

        assertThat(aiAgentEvalGraphQlController.aiAgentEvalTest(5L)).isSameAs(aiAgentEvalTest);
    }

    @Test
    void testTheJudgeDialogMayPickTheJudgeModel() {
        Map<String, Object> configuration = Map.of("rule", "Is polite", "model", "gpt");

        aiAgentEvalGraphQlController.createAiAgentJudge(
            WORKFLOW_ID, "aiAgent_1", "Polite", AiAgentJudgeType.LLM_RULE, configuration);

        ArgumentCaptor<AiAgentJudgeInputDTO> judgeInputCaptor = ArgumentCaptor.forClass(AiAgentJudgeInputDTO.class);

        verify(aiAgentEvalFacade).createAgentJudge(eq(WORKFLOW_ID), eq("aiAgent_1"), judgeInputCaptor.capture(),
            eq(true));

        AiAgentJudgeInputDTO judgeInput = judgeInputCaptor.getValue();

        assertThat(judgeInput.configuration()).isEqualTo(configuration);
    }

    @Test
    void testStartingARunWithoutAFilterRunsEverything() {
        aiAgentEvalGraphQlController.startAiAgentEvalRun(1L, "Run", 2L, null, null);

        verify(aiAgentEvalFacade).startRun(1L, "Run", 2L, List.of(), List.of());
    }
}
