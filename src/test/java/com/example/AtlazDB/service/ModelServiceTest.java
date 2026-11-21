package com.example.AtlazDB.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.AtlazDB.dto.ModelRequestDTO;
import com.example.AtlazDB.model.Model;
import com.example.AtlazDB.repository.ModelRepository;
import com.example.AtlazDB.support.TestData;

@ExtendWith(MockitoExtension.class)
class ModelServiceTest {
    private static final String MODEL_NAME = "Onix";
    private static final String BRAND_NAME = "Fiat";

    private static final String NOT_FOUND = "Model not found.";

    @Mock
    private ModelRepository repository;

    @InjectMocks
    private ModelService service;

    private static ModelRequestDTO request() {
        ModelRequestDTO dto = new ModelRequestDTO();
        dto.setNameModel(MODEL_NAME);
        dto.setNameBrand(BRAND_NAME);
        return dto;
    }

    @Test
    void shouldListAllModels() {
        Model model = TestData.model(1L);
        when(repository.findAll()).thenReturn(List.of(model));

        assertThat(service.listAll()).containsExactly(model);
    }

    @Test
    void shouldFindModelById() {
        Model model = TestData.model(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(model));

        assertThat(service.findById(1L)).isSameAs(model);
    }

    @Test
    void shouldFailWhenModelDoesNotExist() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(1L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage(NOT_FOUND);
    }

    @Test
    void shouldSaveNewModel() {
        when(repository.save(any(Model.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Model saved = service.save(request());

        assertThat(saved.getModelName()).isEqualTo(MODEL_NAME);
        assertThat(saved.getBrandName()).isEqualTo(BRAND_NAME);
    }

    @Test
    void shouldUpdateExistingModel() {
        Model model = TestData.model(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(model));
        when(repository.save(model)).thenReturn(model);

        Model updated = service.update(1L, request());

        assertThat(updated.getModelName()).isEqualTo(MODEL_NAME);
        assertThat(updated.getBrandName()).isEqualTo(BRAND_NAME);
    }

    @Test
    void shouldNotUpdateMissingModel() {
        ModelRequestDTO dto = request();
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(1L, dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage(NOT_FOUND);
        verify(repository, never()).save(any(Model.class));
    }

    @Test
    void shouldDeleteModel() {
        service.delete(1L);

        verify(repository).deleteById(1L);
    }
}
