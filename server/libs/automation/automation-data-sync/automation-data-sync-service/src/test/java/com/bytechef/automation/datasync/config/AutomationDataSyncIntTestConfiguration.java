/*
 * Copyright 2025 ByteChef
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.bytechef.automation.datasync.config;

import com.bytechef.atlas.configuration.repository.WorkflowCrudRepository;
import com.bytechef.atlas.configuration.repository.WorkflowRepository;
import com.bytechef.atlas.configuration.service.WorkflowService;
import com.bytechef.atlas.configuration.service.WorkflowServiceImpl;
import com.bytechef.atlas.execution.service.JobService;
import com.bytechef.automation.configuration.callback.ProjectCallback;
import com.bytechef.automation.configuration.callback.ProjectWorkflowCallback;
import com.bytechef.automation.configuration.domain.WorkspaceConnection;
import com.bytechef.automation.configuration.facade.ProjectDeploymentFacade;
import com.bytechef.automation.configuration.security.ProjectWorkflowConnectionAccessResolver;
import com.bytechef.automation.configuration.service.ProjectDeploymentServiceImpl;
import com.bytechef.automation.configuration.service.ProjectDeploymentWorkflowServiceImpl;
import com.bytechef.automation.configuration.service.ProjectServiceImpl;
import com.bytechef.automation.configuration.service.ProjectWorkflowServiceImpl;
import com.bytechef.automation.configuration.service.WorkspaceConnectionService;
import com.bytechef.commons.data.jdbc.converter.MapWrapperToStringConverter;
import com.bytechef.commons.data.jdbc.converter.StringToMapWrapperConverter;
import com.bytechef.jackson.config.JacksonConfiguration;
import com.bytechef.liquibase.config.LiquibaseConfiguration;
import com.bytechef.platform.component.service.ComponentDefinitionService;
import com.bytechef.platform.component.service.TriggerDefinitionService;
import com.bytechef.platform.configuration.cache.WorkflowCacheManager;
import com.bytechef.platform.configuration.domain.Environment;
import com.bytechef.platform.configuration.service.EnvironmentService;
import com.bytechef.platform.configuration.service.EnvironmentServiceImpl;
import com.bytechef.platform.configuration.service.WorkflowNodeTestOutputServiceImpl;
import com.bytechef.platform.configuration.service.WorkflowTestConfigurationServiceImpl;
import com.bytechef.platform.connection.domain.Connection;
import com.bytechef.platform.connection.service.ConnectionService;
import com.bytechef.platform.workflow.execution.service.PrincipalJobService;
import com.bytechef.test.config.jdbc.AbstractIntTestJdbcConfiguration;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.mockito.Mockito;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.jdbc.repository.config.EnableJdbcAuditing;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * @author Ivica Cardic
 */
@ComponentScan(basePackages = "com.bytechef.automation.datasync")
@EnableAutoConfiguration
@EnableCaching
@Import({
    LiquibaseConfiguration.class, JacksonConfiguration.class, ProjectServiceImpl.class,
    ProjectWorkflowServiceImpl.class, ProjectDeploymentServiceImpl.class, ProjectDeploymentWorkflowServiceImpl.class,
    ProjectWorkflowCallback.class, WorkflowTestConfigurationServiceImpl.class, WorkflowNodeTestOutputServiceImpl.class,
    ProjectWorkflowConnectionAccessResolver.class
})
@Configuration
public class AutomationDataSyncIntTestConfiguration {

    public static final long FOREIGN_WORKSPACE_CONNECTION_ID = 99L;
    public static final long STAGING_CONNECTION_ID = 88L;

    private static final Map<Long, String> CONNECTION_COMPONENT_NAMES = Map.of(
        1L, "csvFile", 2L, "postgresql", 3L, "jsonFile", 5L, "csvFile", 77L, "csvFile", 78L, "csvFile",
        STAGING_CONNECTION_ID, "csvFile", FOREIGN_WORKSPACE_CONNECTION_ID, "csvFile");

    @Bean
    SmartInitializingSingleton connectionRowsInitializer(JdbcTemplate jdbcTemplate) {
        return () -> CONNECTION_COMPONENT_NAMES.forEach((connectionId, componentName) -> jdbcTemplate.update(
            "INSERT INTO connection (id, name, component_name, environment, connection_version, parameters, " +
                "credential_status, type, created_date, created_by, last_modified_date, last_modified_by, version) " +
                "VALUES (?, ?, ?, ?, 1, '{}', 0, 0, now(), 'system', now(), 'system', 1) " +
                "ON CONFLICT (id) DO NOTHING",
            connectionId, componentName + "-" + connectionId, componentName, environmentOf(connectionId)));
    }

    @Bean
    ConnectionService connectionService() {
        ConnectionService connectionService = Mockito.mock(ConnectionService.class);

        Mockito.when(connectionService.getConnection(Mockito.anyLong()))
            .thenAnswer(invocation -> connection(invocation.getArgument(0)));
        Mockito.when(connectionService.fetchConnection(Mockito.anyLong()))
            .thenAnswer(invocation -> Optional.of(connection(invocation.getArgument(0))));

        return connectionService;
    }

    @Bean
    WorkspaceConnectionService workspaceConnectionService() {
        WorkspaceConnectionService workspaceConnectionService = Mockito.mock(WorkspaceConnectionService.class);

        Mockito.when(workspaceConnectionService.getWorkspaceConnections(Mockito.anyLong()))
            .thenAnswer(invocation -> CONNECTION_COMPONENT_NAMES.keySet()
                .stream()
                .filter(connectionId -> connectionId != FOREIGN_WORKSPACE_CONNECTION_ID)
                .map(connectionId -> new WorkspaceConnection(connectionId, invocation.getArgument(0)))
                .toList());

        return workspaceConnectionService;
    }

    @Bean
    ProjectCallback projectCallback() {
        return new ProjectCallback();
    }

    @Bean
    TriggerDefinitionService triggerDefinitionService() {
        return Mockito.mock(TriggerDefinitionService.class);
    }

    @Bean
    ComponentDefinitionService componentDefinitionService() {
        return Mockito.mock(ComponentDefinitionService.class);
    }

    @Bean
    ProjectDeploymentFacade projectDeploymentFacade() {
        return Mockito.mock(ProjectDeploymentFacade.class);
    }

    @Bean
    PrincipalJobService principalJobService() {
        return Mockito.mock(PrincipalJobService.class);
    }

    @Bean
    JobService jobService() {
        return Mockito.mock(JobService.class);
    }

    @Bean
    EnvironmentService environmentService() {
        return new EnvironmentServiceImpl();
    }

    @Bean
    CacheManager cacheManager() {
        return new ConcurrentMapCacheManager();
    }

    @Bean
    WorkflowCacheManager workflowCacheManager() {
        return Mockito.mock(WorkflowCacheManager.class);
    }

    @Bean
    WorkflowService workflowService(
        CacheManager cacheManager, List<WorkflowCrudRepository> workflowCrudRepositories,
        List<WorkflowRepository> workflowRepositories) {

        return new WorkflowServiceImpl(cacheManager, workflowCrudRepositories, workflowRepositories);
    }

    @Bean
    ObjectMapper objectMapper() {
        return JsonMapper.builder()
            .build();
    }

    private static Connection connection(long connectionId) {
        Connection connection = new Connection();

        connection.setId(connectionId);
        connection.setComponentName(CONNECTION_COMPONENT_NAMES.get(connectionId));
        connection.setEnvironmentId(environmentOf(connectionId));

        return connection;
    }

    private static int environmentOf(long connectionId) {
        return connectionId == STAGING_CONNECTION_ID ? Environment.STAGING.ordinal()
            : Environment.DEVELOPMENT.ordinal();
    }

    @EnableJdbcAuditing(auditorAwareRef = "auditorProvider", dateTimeProviderRef = "auditingDateTimeProvider")
    public static class AutomationDataSyncIntTestJdbcConfiguration extends AbstractIntTestJdbcConfiguration {

        private final ObjectMapper objectMapper;

        @SuppressFBWarnings("EI2")
        public AutomationDataSyncIntTestJdbcConfiguration(ObjectMapper objectMapper) {
            this.objectMapper = objectMapper;
        }

        @Override
        protected List<?> userConverters() {
            return Arrays.asList(
                new MapWrapperToStringConverter(objectMapper),
                new StringToMapWrapperConverter(objectMapper));
        }
    }
}
