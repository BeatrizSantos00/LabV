package com.example.AtlazDB.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.AtlazDB.dto.ModelRequestDTO;
import com.example.AtlazDB.model.Model;
import com.example.AtlazDB.service.ModelService;
import com.example.AtlazDB.support.TestData;

@ExtendWith(MockitoExtension.class)
class ModelControllerTest {

    @Mock
    private ModelService service;

    @InjectMocks
    private ModelController controller;

    @Test
    void shouldListModels() {
        Model model = TestData.model(1L);
        when(service.listAll()).thenReturn(List.of(model));

        assertThat(controller.list()).containsExactly(model);
    }

    @Test
    void shouldFindModelById() {
        Model model = TestData.model(1L);
        when(service.findById(1L)).thenReturn(model);

        assertThat(controller.findById(1L)).isSameAs(model);
    }

    @Test
    void shouldCreateModel() {
        Model model = TestData.model(1L);
        ModelRequestDTO dto = new ModelRequestDTO();
        when(service.save(dto)).thenReturn(model);

        assertThat(controller.create(dto)).isSameAs(model);
    }

    @Test
    void shouldUpdateModel() {
        Model model = TestData.model(1L);
        ModelRequestDTO dto = new ModelRequestDTO();
        when(service.update(1L, dto)).thenReturn(model);

        assertThat(controller.update(1L, dto)).isSameAs(model);
    }

    @Test
    void shouldDeleteModel() {
        controller.delete(1L);

        verify(service).delete(1L);
    }
}
