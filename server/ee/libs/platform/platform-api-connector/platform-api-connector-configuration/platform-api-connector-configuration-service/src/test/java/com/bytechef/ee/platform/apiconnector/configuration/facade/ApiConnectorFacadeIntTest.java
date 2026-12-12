/*
 * Copyright 2025 ByteChef
 *
 * Licensed under the ByteChef Enterprise license (the "Enterprise License");
 * you may not use this file except in compliance with the Enterprise License.
 */

package com.bytechef.ee.platform.apiconnector.configuration.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;

import com.bytechef.ee.platform.apiconnector.configuration.config.ApiConnectorIntTestConfiguration;
import com.bytechef.ee.platform.apiconnector.configuration.domain.ApiConnector;
import com.bytechef.ee.platform.apiconnector.configuration.repository.ApiConnectorRepository;
import com.bytechef.file.storage.domain.FileEntry;
import com.bytechef.file.storage.service.FileStorageService;
import com.bytechef.platform.apiconnector.file.storage.ApiConnectorFileStorage;
import com.bytechef.test.config.testcontainers.PostgreSQLContainerConfiguration;
import com.bytechef.test.extension.ObjectMapperSetupExtension;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * @version ee
 *
 * @author Ivica Cardic
 */
@ExtendWith(ObjectMapperSetupExtension.class)
@Import(PostgreSQLContainerConfiguration.class)
@SpringBootTest(classes = ApiConnectorIntTestConfiguration.class, properties = "bytechef.edition=ee")
class ApiConnectorFacadeIntTest {

    private static final String DEFINITIONS_DIRECTORY = "api_connectors/definitions";
    private static final String SPECIFICATIONS_DIRECTORY = "api_connectors/specifications";

    private static final String SPECIFICATION = """
        openapi: 3.0.0
        info:
          title: Pet Store
          description: Manages pets.
          version: 1.0.0
        servers:
          - url: https://api.example.com
        paths:
          /pets:
            get:
              operationId: listPets
              summary: List pets
              responses:
                '200':
                  description: The pets.
        """;

    @Autowired
    private ApiConnectorFacade apiConnectorFacade;

    @MockitoSpyBean
    private ApiConnectorFileStorage apiConnectorFileStorage;

    @Autowired
    private ApiConnectorRepository apiConnectorRepository;

    @Autowired
    private FileStorageService fileStorageService;

    @AfterEach
    void afterEach() {
        apiConnectorRepository.deleteAll();

        for (String directory : Set.of(DEFINITIONS_DIRECTORY, SPECIFICATIONS_DIRECTORY)) {
            for (FileEntry fileEntry : fileStorageService.getFileEntries(directory)) {
                fileStorageService.deleteFile(directory, fileEntry);
            }
        }
    }

    @Test
    void testCreateDeletesTheStoredDefinitionWhenStoringTheSpecificationFails() {
        doThrow(new IllegalStateException("Storage unavailable"))
            .when(apiConnectorFileStorage)
            .storeApiConnectorSpecification(anyString(), anyString());

        assertThatThrownBy(() -> apiConnectorFacade.createApiConnector("pet-store", null, SPECIFICATION))
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("Storage unavailable");

        assertThat(fileStorageService.getFileEntries(DEFINITIONS_DIRECTORY)).isEmpty();
        assertThat(fileStorageService.getFileEntries(SPECIFICATIONS_DIRECTORY)).isEmpty();
        assertThat(apiConnectorRepository.count()).isZero();
    }

    @Test
    void testUpdateKeepsTheCurrentFilesAndDeletesTheNewDefinitionWhenStoringTheSpecificationFails() {
        ApiConnector apiConnector = apiConnectorFacade.createApiConnector("pet-store", null, SPECIFICATION);

        FileEntry definition = apiConnector.getDefinition();
        FileEntry specification = apiConnector.getSpecification();

        doThrow(new IllegalStateException("Storage unavailable"))
            .when(apiConnectorFileStorage)
            .storeApiConnectorSpecification(anyString(), anyString());

        assertThatThrownBy(
            () -> apiConnectorFacade.updateApiConnector(
                apiConnector.getId(), "pet-shop", null, SPECIFICATION, apiConnector.getVersion()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Storage unavailable");

        assertThat(fileStorageService.getFileEntries(DEFINITIONS_DIRECTORY))
            .extracting(FileEntry::getUrl)
            .containsExactly(definition.getUrl());
        assertThat(fileStorageService.getFileEntries(SPECIFICATIONS_DIRECTORY))
            .extracting(FileEntry::getUrl)
            .containsExactly(specification.getUrl());

        ApiConnector storedApiConnector = apiConnectorRepository.findById(apiConnector.getId())
            .orElseThrow();

        assertThat(storedApiConnector.getName()).isEqualTo("pet.store");
        assertThat(storedApiConnector.getDefinition()).isEqualTo(definition);
    }
}
