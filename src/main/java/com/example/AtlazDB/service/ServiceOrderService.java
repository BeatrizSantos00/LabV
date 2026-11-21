package com.example.AtlazDB.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.springframework.stereotype.Service;

import com.example.AtlazDB.dto.ServiceOrderRequestDTO;
import com.example.AtlazDB.enums.UserStatus;
import com.example.AtlazDB.enums.VehicleStatus;
import com.example.AtlazDB.model.ServiceOrder;
import com.example.AtlazDB.model.User;
import com.example.AtlazDB.model.Vehicle;
import com.example.AtlazDB.repository.ServiceOrderRepository;
import com.example.AtlazDB.repository.UserRepository;
import com.example.AtlazDB.repository.VehicleRepository;

@Service
public class ServiceOrderService {

    private final ServiceOrderRepository repository;
    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;
    private final VehicleService vehicleService;

    public ServiceOrderService(ServiceOrderRepository repository,
                               UserRepository userRepository,
                               VehicleRepository vehicleRepository,
                               VehicleService vehicleService) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.vehicleRepository = vehicleRepository;
        this.vehicleService = vehicleService;
    }

    public List<ServiceOrder> listAll() {
        return repository.findAll();
    }

    public ServiceOrder findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Service order not found."));
    }

    public List<ServiceOrder> findByUserId(Long userId) {
        return repository.findByUserIdOrderByDepartureDateDesc(userId);
    }

    public List<ServiceOrder> findByMonthAndYear(int month, int year) {
        LocalDateTime start = LocalDateTime.of(year, month, 1, 0, 0);
        LocalDateTime end = start.plusMonths(1);
        return repository.findByPeriod(start, end);
    }

    public ServiceOrder save(ServiceOrderRequestDTO dto) {
        User user = userRepository.findById(dto.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        Vehicle vehicle = vehicleRepository.findById(dto.getVehicleId())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found."));

        if (!user.getCnhTypes().contains(vehicle.getTipoCnhNecessaria())) {
            throw new BusinessRuleException("User does not have the required CNH for this vehicle.");
        }

        validateArrivalKm(dto.getVehicleId(), dto.getArrivalKm());

        ServiceOrder order = new ServiceOrder();
        order.setServiceType(dto.getServiceType());
        order.setDestinationLocation(dto.getDestinationLocation());
        order.setJustification(dto.getJustification());
        order.setRequester(dto.getRequester());
        order.setDepartureKm(dto.getDepartureKm());
        order.setDepartureDate(dto.getDepartureDate());
        order.setReturnDate(dto.getReturnDate());
        order.setUser(user);
        order.setVehicle(vehicle);

        if (dto.getArrivalKm() != null && dto.getReturnDate() != null) {
            order.setArrivalKm(dto.getArrivalKm());
        }

        ServiceOrder saved = repository.save(order);

        vehicle.setVehicleStatus(VehicleStatus.EM_USO);
        vehicleRepository.save(vehicle);

        user.setUserStatus(UserStatus.EM_CAMPO);
        userRepository.save(user);

        if (saved.getArrivalKm() != null) {
            vehicleService.updateCurrentKm(saved.getVehicle().getId());
        }

        return saved;
    }

    public void delete(Long id) {
        repository.deleteById(id);
    }

    public ServiceOrder update(Long id, ServiceOrderRequestDTO dto) {
        ServiceOrder serviceOrder = findById(id);
        BigDecimal arrivalKm = dto.getArrivalKm();

        // the km can never decrease
        if (arrivalKm != null) {
            Double vehicleKm = serviceOrder.getVehicle().getKm();
            double currentKm = vehicleKm != null ? vehicleKm : 0.0;
            if (arrivalKm.doubleValue() < currentKm) {
                throw new BusinessRuleException("Cannot reduce vehicle km. Current value: " + currentKm);
            }
        }

        // only the arrival fields are updated
        if (arrivalKm != null && dto.getReturnDate() != null) {
            serviceOrder.setArrivalKm(arrivalKm);
            serviceOrder.setReturnDate(dto.getReturnDate());
        }

        ServiceOrder updated = repository.save(serviceOrder);

        Vehicle vehicle = serviceOrder.getVehicle();
        vehicle.setVehicleStatus(VehicleStatus.DISPONIVEL);
        vehicleRepository.save(vehicle);

        User user = serviceOrder.getUser();
        user.setUserStatus(UserStatus.DISPONIVEL);
        userRepository.save(user);

        vehicleService.updateCurrentKm(vehicle.getId());

        return updated;
    }

    public Long countServiceOrdersByDateInterval(LocalDate startDate, LocalDate endDate) {
        // From the first second of the start day to the last instant of the end day
        LocalDateTime startOfDay = startDate.atStartOfDay();
        LocalDateTime endOfDay = endDate.atTime(LocalTime.MAX);
        return repository.countByDepartureDateBetween(startOfDay, endOfDay);
    }

    public List<ServiceOrder> findByInterval(LocalDate startDate, LocalDate endDate) {
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atTime(23, 59, 59);
        return repository.findByPeriod(start, end);
    }

    private void validateArrivalKm(Long vehicleId, BigDecimal arrivalKm) {
        if (arrivalKm == null) {
            return;
        }

        ServiceOrder last = repository
                .findTopByVehicleIdAndReturnDateIsNotNullOrderByReturnDateDesc(vehicleId);

        if (last != null && last.getArrivalKm() != null && arrivalKm.compareTo(last.getArrivalKm()) < 0) {
            throw new BusinessRuleException(
                    "Km cannot be less than the last recorded (" + last.getArrivalKm() + ")");
        }
    }
}
