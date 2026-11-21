package com.example.AtlazDB.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;

import com.example.AtlazDB.dto.VehicleRequestDTO;
import com.example.AtlazDB.dto.VehicleResponseDTO;
import com.example.AtlazDB.enums.CnhType;
import com.example.AtlazDB.enums.VehicleStatus;
import com.example.AtlazDB.model.Model;
import com.example.AtlazDB.model.ServiceOrder;
import com.example.AtlazDB.model.User;
import com.example.AtlazDB.model.Vehicle;
import com.example.AtlazDB.repository.ModelRepository;
import com.example.AtlazDB.repository.RefuelingRepository;
import com.example.AtlazDB.repository.ServiceOrderRepository;
import com.example.AtlazDB.repository.UserRepository;
import com.example.AtlazDB.repository.VehicleRepository;

@Service
public class VehicleService {

    private static final String VEHICLE_NOT_FOUND = "Vehicle not found.";
    private static final String MODEL_NOT_FOUND = "Model not found.";

    private final VehicleRepository repository;
    private final ModelRepository modelRepository;
    private final ServiceOrderRepository serviceOrderRepository;
    private final UserRepository userRepository;
    private final RefuelingRepository refuelingRepository;

    public VehicleService(VehicleRepository repository,
                          ModelRepository modelRepository,
                          ServiceOrderRepository serviceOrderRepository,
                          UserRepository userRepository,
                          RefuelingRepository refuelingRepository) {
        this.repository = repository;
        this.modelRepository = modelRepository;
        this.serviceOrderRepository = serviceOrderRepository;
        this.userRepository = userRepository;
        this.refuelingRepository = refuelingRepository;
    }

    public List<VehicleResponseDTO> findAvailableVehiclesByUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        return repository.findAll()
                .stream()
                .filter(vehicle -> vehicle.getVehicleStatus() == VehicleStatus.DISPONIVEL)
                .filter(vehicle -> user.getCnhTypes().contains(vehicle.getTipoCnhNecessaria()))
                .map(VehicleResponseDTO::new)
                .toList();
    }

    public List<VehicleResponseDTO> listAll() {
        return repository.findAll()
                .stream()
                .map(VehicleResponseDTO::new)
                .toList();
    }

    public VehicleResponseDTO findById(Long id) {
        return new VehicleResponseDTO(findEntityById(id));
    }

    public VehicleResponseDTO save(VehicleRequestDTO dto) {
        Model model = findModel(dto.getModelId());

        double km = dto.getKm() != null ? dto.getKm() : 0.0;

        Vehicle vehicle = new Vehicle();
        vehicle.setPrefix(dto.getPrefix());
        vehicle.setType(dto.getType());
        vehicle.setFuelType(dto.getFuelType());
        vehicle.setTipoCnhNecessaria(dto.getTipoCnhNecessaria() != null ? dto.getTipoCnhNecessaria() : CnhType.B);
        vehicle.setModel(model);
        vehicle.setVehicleStatus(dto.getStatus() != null ? dto.getStatus() : VehicleStatus.DISPONIVEL);
        vehicle.setKm(km);

        // When not informed, the oil change km defaults to the current km + 10,000
        vehicle.setKmTrocaOleo(BigDecimal.valueOf(dto.getKmTrocaOleo() != null ? dto.getKmTrocaOleo() : km + 10000));

        return new VehicleResponseDTO(repository.save(vehicle));
    }

    public void delete(Long id) {
        repository.deleteById(id);
    }

    public VehicleResponseDTO update(Long id, VehicleRequestDTO dto) {
        Vehicle vehicle = findEntityById(id);
        Model model = findModel(dto.getModelId());

        if (dto.getStatus() == VehicleStatus.DESATIVADA
                && serviceOrderRepository.existsByVehicleIdAndReturnDateIsNull(id)) {
            throw new BusinessRuleException(
                    "Não é possível inativar a viatura porque ela está vinculada a uma Ordem de Serviço em andamento.");
        }

        vehicle.setPrefix(dto.getPrefix());
        vehicle.setType(dto.getType());
        vehicle.setFuelType(dto.getFuelType());
        vehicle.setModel(model);

        if (dto.getStatus() != null) {
            vehicle.setVehicleStatus(dto.getStatus());
        }
        if (dto.getKm() != null) {
            vehicle.setKm(dto.getKm());
        }
        if (dto.getTipoCnhNecessaria() != null) {
            vehicle.setTipoCnhNecessaria(dto.getTipoCnhNecessaria());
        }

        return new VehicleResponseDTO(repository.save(vehicle));
    }

    public void updateCurrentKm(Long vehicleId) {
        ServiceOrder last = serviceOrderRepository
                .findTopByVehicleIdAndReturnDateIsNotNullOrderByReturnDateDesc(vehicleId);

        if (last != null && last.getArrivalKm() != null) {
            Vehicle vehicle = findEntityById(vehicleId);
            vehicle.setKm(last.getArrivalKm().doubleValue());
            repository.save(vehicle);
        }
    }

    public Double calculateAverageConsumption(Long id) {
        return FuelConsumptionCalculator
                .averageKmPerLiter(refuelingRepository.findByVehicleId(id))
                .doubleValue();
    }

    public VehicleResponseDTO atualizarKmTrocaOleo(Long id, BigDecimal kmTrocaOleo) {
        Vehicle vehicle = findEntityById(id);
        vehicle.setKmTrocaOleo(kmTrocaOleo);
        return new VehicleResponseDTO(repository.save(vehicle));
    }

    private Vehicle findEntityById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(VEHICLE_NOT_FOUND));
    }

    private Model findModel(Long modelId) {
        return modelRepository.findById(modelId)
                .orElseThrow(() -> new ResourceNotFoundException(MODEL_NOT_FOUND));
    }
}
