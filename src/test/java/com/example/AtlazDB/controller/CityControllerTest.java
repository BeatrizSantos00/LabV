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

import com.example.AtlazDB.dto.CityRequestDTO;
import com.example.AtlazDB.model.City;
import com.example.AtlazDB.service.CityService;
import com.example.AtlazDB.support.TestData;

@ExtendWith(MockitoExtension.class)
class CityControllerTest {

    @Mock
    private CityService service;

    @InjectMocks
    private CityController controller;

    @Test
    void shouldListCities() {
        City city = TestData.city(1L);
        when(service.listAll()).thenReturn(List.of(city));

        assertThat(controller.list()).containsExactly(city);
    }

    @Test
    void shouldFindCityById() {
        City city = TestData.city(1L);
        when(service.findById(1L)).thenReturn(city);

        assertThat(controller.findById(1L)).isSameAs(city);
    }

    @Test
    void shouldCreateCity() {
        City city = TestData.city(1L);
        CityRequestDTO dto = new CityRequestDTO();
        when(service.save(dto)).thenReturn(city);

        assertThat(controller.create(dto)).isSameAs(city);
    }

    @Test
    void shouldUpdateCity() {
        City city = TestData.city(1L);
        CityRequestDTO dto = new CityRequestDTO();
        when(service.update(1L, dto)).thenReturn(city);

        assertThat(controller.update(1L, dto)).isSameAs(city);
    }

    @Test
    void shouldDeleteCity() {
        controller.delete(1L);

        verify(service).delete(1L);
    }
}
