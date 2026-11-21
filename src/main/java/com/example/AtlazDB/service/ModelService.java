package com.example.AtlazDB.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.example.AtlazDB.dto.ModelRequestDTO;
import com.example.AtlazDB.model.Model;
import com.example.AtlazDB.repository.ModelRepository;

@Service
public class ModelService {

    private final ModelRepository repository;

    public ModelService(ModelRepository repository) {
        this.repository = repository;
    }

    public List<Model> listAll() {
        return repository.findAll();
    }

    public Model findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Model not found."));
    }

    public Model save(ModelRequestDTO dto) {
        return repository.save(fill(new Model(), dto));
    }

    public void delete(Long id) {
        repository.deleteById(id);
    }

    public Model update(Long id, ModelRequestDTO dto) {
        return repository.save(fill(findById(id), dto));
    }

    private static Model fill(Model model, ModelRequestDTO dto) {
        model.setModelName(dto.getNameModel());
        model.setBrandName(dto.getNameBrand());
        return model;
    }
}
