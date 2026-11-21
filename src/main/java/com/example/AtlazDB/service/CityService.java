package com.example.AtlazDB.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.example.AtlazDB.dto.CityRequestDTO;
import com.example.AtlazDB.model.City;
import com.example.AtlazDB.repository.CityRepository;

@Service
public class CityService {

    private final CityRepository repository;

    public CityService(CityRepository repository) {
        this.repository = repository;
    }

    public List<City> listAll() {
        return repository.findAll();
    }

    public City findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("City not found."));
    }

    public City save(CityRequestDTO dto) {
        return repository.save(fill(new City(), dto));
    }

    public void delete(Long id) {
        repository.deleteById(id);
    }

    public City update(Long id, CityRequestDTO dto) {
        return repository.save(fill(findById(id), dto));
    }

    private static City fill(City city, CityRequestDTO dto) {
        city.setName(dto.getName());
        city.setUf(dto.getUf());
        return city;
    }
}
