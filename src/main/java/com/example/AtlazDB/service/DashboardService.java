package com.example.AtlazDB.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.example.AtlazDB.dto.DashboardResponseDTO;
import com.example.AtlazDB.enums.Profile;
import com.example.AtlazDB.enums.UserStatus;
import com.example.AtlazDB.enums.VehicleStatus;
import com.example.AtlazDB.repository.RefuelingRepository;
import com.example.AtlazDB.repository.ServiceOrderRepository;
import com.example.AtlazDB.repository.UserRepository;
import com.example.AtlazDB.repository.VehicleRepository;
import com.example.AtlazDB.repository.projection.AtividadeProjection;

@Service
public class DashboardService {

    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;
    private final ServiceOrderRepository serviceOrderRepository;
    private final RefuelingRepository refuelingRepository;

    public DashboardService(
            VehicleRepository vehicleRepository,
            UserRepository userRepository,
            ServiceOrderRepository serviceOrderRepository,
            RefuelingRepository refuelingRepository
    ) {
        this.vehicleRepository = vehicleRepository;
        this.userRepository = userRepository;
        this.serviceOrderRepository = serviceOrderRepository;
        this.refuelingRepository = refuelingRepository;
    }

    public DashboardResponseDTO getDashboard() {
        return new DashboardResponseDTO(
                new DashboardResponseDTO.DataContainer(
                        buildMetrics(),
                        buildVehicleKm(),
                        buildTodayActivities()
                )
        );
    }

    private DashboardResponseDTO.Metrics buildMetrics() {
        return new DashboardResponseDTO.Metrics(
                vehicleRepository.countByVehicleStatus(VehicleStatus.EM_USO),
                vehicleRepository.countByVehicleStatus(VehicleStatus.DISPONIVEL),
                (int) userRepository.countByProfileAndUserStatus(Profile.TECNICO, UserStatus.EM_CAMPO),
                FuelConsumptionCalculator.averageKmPerLiter(refuelingRepository.findAll()),
                BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        );
    }

    private List<DashboardResponseDTO.VehicleKm> buildVehicleKm() {
        // Empty list, waiting for future queries
        return new ArrayList<>();
    }

    private List<DashboardResponseDTO.TodayActivity> buildTodayActivities() {
        List<DashboardResponseDTO.TodayActivity> activities = new ArrayList<>();

        serviceOrderRepository.findOrdensDeHoje()
                .stream()
                .map(this::toTodayActivity)
                .forEach(activities::add);

        refuelingRepository.findAbastecimentosDeHoje()
                .stream()
                .map(this::toTodayActivity)
                .forEach(activities::add);

        return activities;
    }

    private DashboardResponseDTO.TodayActivity toTodayActivity(AtividadeProjection projection) {
        return new DashboardResponseDTO.TodayActivity(
                projection.getId(),
                projection.getTipo(),
                projection.getPrefixoViatura(),
                projection.getNomeTecnico(),
                projection.getDescricao(),
                projection.getStatus(),
                projection.getCorStatus()
        );
    }
}
