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

import com.example.AtlazDB.dto.CityRequestDTO;
import com.example.AtlazDB.model.City;
import com.example.AtlazDB.repository.CityRepository;
import com.example.AtlazDB.support.TestData;

@ExtendWith(MockitoExtension.class)
class CityServiceTest {
    private static final String CITY_NAME = "Taubaté";
    private static final String CITY_UF = "SP";

    private static final String NOT_FOUND = "City not found.";

    @Mock
    private CityRepository repository;

    @InjectMocks
    private CityService service;

    private static CityRequestDTO request() {
        CityRequestDTO dto = new CityRequestDTO();
        dto.setName(CITY_NAME);
        dto.setUf(CITY_UF);
        return dto;
    }

    @Test
    void shouldListAllCities() {
        City city = TestData.city(1L);
        when(repository.findAll()).thenReturn(List.of(city));

        assertThat(service.listAll()).containsExactly(city);
    }

    @Test
    void shouldFindCityById() {
        City city = TestData.city(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(city));

        assertThat(service.findById(1L)).isSameAs(city);
    }

    @Test
    void shouldFailWhenCityDoesNotExist() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(1L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage(NOT_FOUND);
    }

    @Test
    void shouldSaveNewCity() {
        when(repository.save(any(City.class))).thenAnswer(invocation -> invocation.getArgument(0));

        City saved = service.save(request());

        assertThat(saved.getName()).isEqualTo(CITY_NAME);
        assertThat(saved.getUf()).isEqualTo(CITY_UF);
    }

    @Test
    void shouldUpdateExistingCity() {
        City city = TestData.city(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(city));
        when(repository.save(city)).thenReturn(city);

        City updated = service.update(1L, request());

        assertThat(updated.getName()).isEqualTo(CITY_NAME);
        assertThat(updated.getId()).isEqualTo(1L);
    }

    @Test
    void shouldNotUpdateMissingCity() {
        CityRequestDTO dto = request();
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(1L, dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage(NOT_FOUND);
        verify(repository, never()).save(any(City.class));
    }

    @Test
    void shouldDeleteCity() {
        service.delete(1L);

        verify(repository).deleteById(1L);
    }
}
