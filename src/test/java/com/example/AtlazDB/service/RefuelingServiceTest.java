package com.example.AtlazDB.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.AtlazDB.dto.RefuelingRequestDTO;
import com.example.AtlazDB.enums.CnhType;
import com.example.AtlazDB.enums.FuelType;
import com.example.AtlazDB.enums.UserStatus;
import com.example.AtlazDB.enums.VehicleStatus;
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
import com.example.AtlazDB.support.TestData;

@ExtendWith(MockitoExtension.class)
class RefuelingServiceTest {

    private static final String RECEIPT = "NF-100";
    private static final String USER_NOT_FOUND = "User not found.";
    private static final String VEHICLE_NOT_FOUND = "Vehicle not found.";
    private static final String CITY_NOT_FOUND = "City not found.";
    private static final String ORDER_NOT_FOUND = "Service order not found.";
    private static final String REFUELING_NOT_FOUND = "Refueling not found.";
    private static final LocalDateTime DATE_TIME = LocalDateTime.of(2026, 4, 2, 17, 36, 17);

    @Mock
    private RefuelingRepository repository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private CityRepository cityRepository;

    @Mock
    private ServiceOrderRepository serviceOrderRepository;

    @InjectMocks
    private RefuelingService service;

    private User user;
    private Vehicle vehicle;
    private City city;

    private static RefuelingRequestDTO request(Long serviceOrderId) {
        RefuelingRequestDTO dto = new RefuelingRequestDTO();
        dto.setDateTime(DATE_TIME);
        dto.setLiters(new BigDecimal("40"));
        dto.setTotalValue(new BigDecimal("240"));
        dto.setReceiptNumber(RECEIPT);
        dto.setUserId(1L);
        dto.setVehicleId(2L);
        dto.setCityId(3L);
        dto.setServiceOrderId(serviceOrderId);
        return dto;
    }

    private void stubUser() {
        user = TestData.user(1L, UserStatus.DISPONIVEL, CnhType.B);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
    }

    private void stubVehicle() {
        vehicle = TestData.vehicle(2L, "US01", VehicleStatus.DISPONIVEL, CnhType.B);
        when(vehicleRepository.findById(2L)).thenReturn(Optional.of(vehicle));
    }

    private void stubCity() {
        city = TestData.city(3L);
        when(cityRepository.findById(3L)).thenReturn(Optional.of(city));
    }

    private void stubLookups() {
        stubUser();
        stubVehicle();
        stubCity();
    }

    @Test
    void shouldSaveRefuelingWithoutServiceOrder() {
        stubLookups();
        when(repository.save(any(Refueling.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Refueling saved = service.save(request(null));

        assertThat(saved.getTotalValue()).isEqualByComparingTo(new BigDecimal("240"));
        assertThat(saved.getLiters()).isEqualByComparingTo(new BigDecimal("40"));
        assertThat(saved.getDateTime()).isEqualTo(DATE_TIME);
        assertThat(saved.getReceiptNumber()).isEqualTo(RECEIPT);
        assertThat(saved.getUser()).isSameAs(user);
        assertThat(saved.getVehicle()).isSameAs(vehicle);
        assertThat(saved.getCity()).isSameAs(city);
        assertThat(saved.getServiceOrder()).isNull();
        assertThat(saved.getCurrentKm()).isNull();
    }

    @Test
    void shouldUseTheArrivalKmOfTheServiceOrderAsCurrentKm() {
        stubLookups();
        ServiceOrder order = TestData.order(7L, vehicle, user, BigDecimal.ZERO, new BigDecimal("250"));
        when(serviceOrderRepository.findById(7L)).thenReturn(Optional.of(order));
        when(repository.save(any(Refueling.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Refueling saved = service.save(request(7L));

        assertThat(saved.getServiceOrder()).isSameAs(order);
        assertThat(saved.getCurrentKm()).isEqualByComparingTo(new BigDecimal("250"));
    }

    @Test
    void shouldLeaveCurrentKmEmptyWhenTheServiceOrderHasNoArrival() {
        stubLookups();
        ServiceOrder order = TestData.order(7L, vehicle, user, BigDecimal.ZERO, null);
        when(serviceOrderRepository.findById(7L)).thenReturn(Optional.of(order));
        when(repository.save(any(Refueling.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Refueling saved = service.save(request(7L));

        assertThat(saved.getCurrentKm()).isNull();
    }

    @Test
    void shouldRejectRefuelingOfMissingUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());
        RefuelingRequestDTO dto = request(null);

        assertThatThrownBy(() -> service.save(dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage(USER_NOT_FOUND);
    }

    @Test
    void shouldRejectRefuelingOfMissingVehicle() {
        stubUser();
        when(vehicleRepository.findById(2L)).thenReturn(Optional.empty());
        RefuelingRequestDTO dto = request(null);

        assertThatThrownBy(() -> service.save(dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage(VEHICLE_NOT_FOUND);
    }

    @Test
    void shouldRejectRefuelingOfMissingCity() {
        stubUser();
        stubVehicle();
        when(cityRepository.findById(3L)).thenReturn(Optional.empty());
        RefuelingRequestDTO dto = request(null);

        assertThatThrownBy(() -> service.save(dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage(CITY_NOT_FOUND);
    }

    @Test
    void shouldRejectRefuelingOfMissingServiceOrder() {
        stubLookups();
        when(serviceOrderRepository.findById(7L)).thenReturn(Optional.empty());
        RefuelingRequestDTO dto = request(7L);

        assertThatThrownBy(() -> service.save(dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage(ORDER_NOT_FOUND);
        verify(repository, never()).save(any(Refueling.class));
    }

    @Test
    void shouldUpdateExistingRefueling() {
        stubLookups();
        Refueling existing = TestData.refueling(10L, null, BigDecimal.ONE);
        existing.setCurrentKm(new BigDecimal("999"));
        when(repository.findById(10L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        Refueling updated = service.update(10L, request(null));

        assertThat(updated.getId()).isEqualTo(10L);
        assertThat(updated.getLiters()).isEqualByComparingTo(new BigDecimal("40"));
        assertThat(updated.getReceiptNumber()).isEqualTo(RECEIPT);
        assertThat(updated.getCurrentKm()).isNull();
    }

    @Test
    void shouldNotUpdateMissingRefueling() {
        when(repository.findById(10L)).thenReturn(Optional.empty());
        RefuelingRequestDTO dto = request(null);

        assertThatThrownBy(() -> service.update(10L, dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage(REFUELING_NOT_FOUND);
    }

    @Test
    void shouldFindRefuelingById() {
        Refueling refueling = TestData.refueling(10L, null, BigDecimal.ONE);
        when(repository.findById(10L)).thenReturn(Optional.of(refueling));

        assertThat(service.findById(10L)).isSameAs(refueling);
    }

    @Test
    void shouldListAllRefuelings() {
        Refueling refueling = TestData.refueling(10L, null, BigDecimal.ONE);
        when(repository.findAll()).thenReturn(List.of(refueling));

        assertThat(service.listAll()).containsExactly(refueling);
    }

    @Test
    void shouldDeleteRefueling() {
        service.delete(10L);

        verify(repository).deleteById(10L);
    }

    @Test
    void shouldSearchByFuelTypeFirst() {
        Refueling refueling = TestData.refueling(10L, null, BigDecimal.ONE);
        when(repository.findByFuelType(FuelType.DIESEL)).thenReturn(List.of(refueling));

        List<Refueling> result = service.searchWithFilters(FuelType.DIESEL, BigDecimal.TEN, BigDecimal.TEN);

        assertThat(result).containsExactly(refueling);
    }

    @Test
    void shouldSearchByTotalValueWhenThereIsNoFuelType() {
        Refueling refueling = TestData.refueling(10L, null, BigDecimal.ONE);
        when(repository.findByTotalValueGreaterThan(BigDecimal.TEN)).thenReturn(List.of(refueling));

        List<Refueling> result = service.searchWithFilters(null, BigDecimal.TEN, BigDecimal.ONE);

        assertThat(result).containsExactly(refueling);
    }

    @Test
    void shouldSearchByCurrentKmWhenThereAreNoOtherFilters() {
        Refueling refueling = TestData.refueling(10L, null, BigDecimal.ONE);
        when(repository.findByCurrentKmGreaterThan(BigDecimal.TEN)).thenReturn(List.of(refueling));

        List<Refueling> result = service.searchWithFilters(null, null, BigDecimal.TEN);

        assertThat(result).containsExactly(refueling);
    }

    @Test
    void shouldListEverythingWhenThereAreNoFilters() {
        Refueling refueling = TestData.refueling(10L, null, BigDecimal.ONE);
        when(repository.findAll()).thenReturn(List.of(refueling));

        assertThat(service.searchWithFilters(null, null, null)).containsExactly(refueling);
    }

    @Test
    void shouldFindRefuelingsOfAMonth() {
        Refueling refueling = TestData.refueling(10L, null, BigDecimal.ONE);
        LocalDateTime start = LocalDateTime.of(2026, 4, 1, 0, 0);
        when(repository.findByPeriod(start, start.plusMonths(1))).thenReturn(List.of(refueling));

        assertThat(service.findByMonthAndYear(4, 2026)).containsExactly(refueling);
    }

    @Test
    void shouldFindRefuelingsOfAnInterval() {
        Refueling refueling = TestData.refueling(10L, null, BigDecimal.ONE);
        LocalDateTime start = LocalDateTime.of(2026, 4, 1, 0, 0);
        LocalDateTime end = LocalDateTime.of(2026, 4, 30, 23, 59, 59);
        when(repository.findByPeriod(start, end)).thenReturn(List.of(refueling));

        List<Refueling> result = service.findByInterval(LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 30));

        assertThat(result).containsExactly(refueling);
    }

    @Test
    void shouldCountRefuelingsOfAnInterval() {
        LocalDate startDate = LocalDate.of(2026, 4, 1);
        LocalDate endDate = LocalDate.of(2026, 4, 30);
        when(repository.countByDateTimeBetween(startDate.atStartOfDay(), endDate.atTime(LocalTime.MAX)))
                .thenReturn(4L);

        assertThat(service.countRefuelingsByDateInterval(startDate, endDate)).isEqualTo(4L);
    }
}
