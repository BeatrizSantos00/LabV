package com.example.AtlazDB.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.springframework.stereotype.Service;

import com.example.AtlazDB.dto.RefuelingRequestDTO;
import com.example.AtlazDB.enums.FuelType;
import com.example.AtlazDB.model.City;
import com.example.AtlazDB.model.Refueling;
import com.example.AtlazDB.model.ServiceOrder;
import com.example.AtlazDB.model.User;
import com.example.AtlazDB.model.Vehicle;
import com.example.AtlazDB.repository.CityRepository;
import com.example.AtlazDB.repository.RefuelingRepository;
import com.example.AtlazDB.repository.ServiceOrderRepository;
import com.example.AtlazDB.repository.UserRepository;
import com.example.AtlazDB.repository.VehicleRepository;

@Service
public class RefuelingService {

    private final RefuelingRepository repository;
    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;
    private final CityRepository cityRepository;
    private final ServiceOrderRepository serviceOrderRepository;

    public RefuelingService(RefuelingRepository repository,
                            UserRepository userRepository,
                            VehicleRepository vehicleRepository,
                            CityRepository cityRepository,
                            ServiceOrderRepository serviceOrderRepository) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.vehicleRepository = vehicleRepository;
        this.cityRepository = cityRepository;
        this.serviceOrderRepository = serviceOrderRepository;
    }

    public List<Refueling> listAll() {
        return repository.findAll();
    }

    public Refueling findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Refueling not found."));
    }

    public Refueling save(RefuelingRequestDTO dto) {
        return repository.save(fill(new Refueling(), dto));
    }

    public Refueling update(Long id, RefuelingRequestDTO dto) {
        return repository.save(fill(findById(id), dto));
    }

    public void delete(Long id) {
        repository.deleteById(id);
    }

    public List<Refueling> searchWithFilters(FuelType fuelType, BigDecimal totalValue, BigDecimal currentKm) {
        if (fuelType != null) {
            return repository.findByFuelType(fuelType);
        }

        if (totalValue != null) {
            return repository.findByTotalValueGreaterThan(totalValue);
        }

        if (currentKm != null) {
            return repository.findByCurrentKmGreaterThan(currentKm);
        }

        return repository.findAll();
    }

    public List<Refueling> findByMonthAndYear(int month, int year) {
        LocalDateTime start = LocalDateTime.of(year, month, 1, 0, 0);
        LocalDateTime end = start.plusMonths(1);
        return repository.findByPeriod(start, end);
    }

    public Long countRefuelingsByDateInterval(LocalDate startDate, LocalDate endDate) {
        LocalDateTime startOfDay = startDate.atStartOfDay();
        LocalDateTime endOfDay = endDate.atTime(LocalTime.MAX);
        return repository.countByDateTimeBetween(startOfDay, endOfDay);
    }

    public List<Refueling> findByInterval(LocalDate startDate, LocalDate endDate) {
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atTime(23, 59, 59);
        return repository.findByPeriod(start, end);
    }

    private Refueling fill(Refueling refueling, RefuelingRequestDTO dto) {
        User user = userRepository.findById(dto.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        Vehicle vehicle = vehicleRepository.findById(dto.getVehicleId())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found."));
        City city = cityRepository.findById(dto.getCityId())
                .orElseThrow(() -> new ResourceNotFoundException("City not found."));
        ServiceOrder serviceOrder = findOptionalServiceOrder(dto.getServiceOrderId());

        refueling.setTotalValue(dto.getTotalValue());
        refueling.setLiters(dto.getLiters());
        refueling.setDateTime(dto.getDateTime());
        refueling.setReceiptNumber(dto.getReceiptNumber());
        refueling.setUser(user);
        refueling.setVehicle(vehicle);
        refueling.setCity(city);
        refueling.setServiceOrder(serviceOrder);

        // the current km is only known when the service order has an arrival registered
        refueling.setCurrentKm(serviceOrder != null ? serviceOrder.getArrivalKm() : null);

        return refueling;
    }

    // the service order is optional
    private ServiceOrder findOptionalServiceOrder(Long serviceOrderId) {
        if (serviceOrderId == null) {
            return null;
        }
        return serviceOrderRepository.findById(serviceOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("Service order not found."));
    }
}
