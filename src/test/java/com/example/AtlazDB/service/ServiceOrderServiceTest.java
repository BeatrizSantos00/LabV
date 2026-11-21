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

import com.example.AtlazDB.dto.ServiceOrderRequestDTO;
import com.example.AtlazDB.enums.CnhType;
import com.example.AtlazDB.enums.OccurrenceType;
import com.example.AtlazDB.enums.UserStatus;
import com.example.AtlazDB.enums.VehicleStatus;
import com.example.AtlazDB.model.ServiceOrder;
import com.example.AtlazDB.model.User;
import com.example.AtlazDB.model.Vehicle;
import com.example.AtlazDB.repository.ServiceOrderRepository;
import com.example.AtlazDB.repository.UserRepository;
import com.example.AtlazDB.repository.VehicleRepository;
import com.example.AtlazDB.support.TestData;

@ExtendWith(MockitoExtension.class)
class ServiceOrderServiceTest {

    private static final LocalDateTime DEPARTURE = LocalDateTime.of(2026, 4, 2, 8, 0, 1);
    private static final LocalDateTime RETURN = LocalDateTime.of(2026, 4, 2, 18, 0, 1);

    @Mock
    private ServiceOrderRepository repository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private VehicleService vehicleService;

    @InjectMocks
    private ServiceOrderService service;

    private User user;
    private Vehicle vehicle;

    private void stubUserAndVehicle() {
        user = TestData.user(1L, UserStatus.DISPONIVEL, CnhType.B);
        vehicle = TestData.vehicle(2L, "US01", VehicleStatus.DISPONIVEL, CnhType.B);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(vehicleRepository.findById(2L)).thenReturn(Optional.of(vehicle));
    }

    private static ServiceOrderRequestDTO request(BigDecimal arrivalKm, LocalDateTime returnDate) {
        ServiceOrderRequestDTO dto = new ServiceOrderRequestDTO();
        dto.setServiceType(OccurrenceType.AUDITORIA);
        dto.setDestinationLocation("Taubaté");
        dto.setJustification("Audit visit");
        dto.setRequester("Requester");
        dto.setDepartureKm(new BigDecimal("100"));
        dto.setArrivalKm(arrivalKm);
        dto.setDepartureDate(DEPARTURE);
        dto.setReturnDate(returnDate);
        dto.setUserId(1L);
        dto.setVehicleId(2L);
        return dto;
    }

    private void stubLastOrder(BigDecimal lastArrivalKm) {
        ServiceOrder last = TestData.order(9L, vehicle, user, BigDecimal.ZERO, lastArrivalKm);
        when(repository.findTopByVehicleIdAndReturnDateIsNotNullOrderByReturnDateDesc(2L)).thenReturn(last);
    }

    private void stubSaveEchoesArgument() {
        when(repository.save(any(ServiceOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void shouldCreateOpenServiceOrderAndMarkUserAndVehicleAsBusy() {
        stubUserAndVehicle();
        stubSaveEchoesArgument();

        ServiceOrder saved = service.save(request(null, null));

        assertThat(saved.getServiceType()).isEqualTo(OccurrenceType.AUDITORIA);
        assertThat(saved.getDestinationLocation()).isEqualTo("Taubaté");
        assertThat(saved.getJustification()).isEqualTo("Audit visit");
        assertThat(saved.getRequester()).isEqualTo("Requester");
        assertThat(saved.getDepartureKm()).isEqualByComparingTo(new BigDecimal("100"));
        assertThat(saved.getDepartureDate()).isEqualTo(DEPARTURE);
        assertThat(saved.getArrivalKm()).isNull();
        assertThat(vehicle.getVehicleStatus()).isEqualTo(VehicleStatus.EM_USO);
        assertThat(user.getUserStatus()).isEqualTo(UserStatus.EM_CAMPO);
        verify(vehicleRepository).save(vehicle);
        verify(userRepository).save(user);
        verify(vehicleService, never()).updateCurrentKm(any(Long.class));
    }

    @Test
    void shouldCreateCompletedServiceOrderAndUpdateTheVehicleKm() {
        stubUserAndVehicle();
        stubSaveEchoesArgument();
        when(repository.findTopByVehicleIdAndReturnDateIsNotNullOrderByReturnDateDesc(2L)).thenReturn(null);

        ServiceOrder saved = service.save(request(new BigDecimal("150"), RETURN));

        assertThat(saved.getArrivalKm()).isEqualByComparingTo(new BigDecimal("150"));
        assertThat(saved.getReturnDate()).isEqualTo(RETURN);
        verify(vehicleService).updateCurrentKm(2L);
    }

    @Test
    void shouldIgnoreArrivalKmWhenThereIsNoReturnDate() {
        stubUserAndVehicle();
        stubSaveEchoesArgument();
        when(repository.findTopByVehicleIdAndReturnDateIsNotNullOrderByReturnDateDesc(2L)).thenReturn(null);

        ServiceOrder saved = service.save(request(new BigDecimal("150"), null));

        assertThat(saved.getArrivalKm()).isNull();
        verify(vehicleService, never()).updateCurrentKm(any(Long.class));
    }

    @Test
    void shouldAcceptArrivalKmWhenTheLastServiceOrderHasNoArrivalKm() {
        stubUserAndVehicle();
        stubSaveEchoesArgument();
        stubLastOrder(null);

        ServiceOrder saved = service.save(request(new BigDecimal("150"), RETURN));

        assertThat(saved.getArrivalKm()).isEqualByComparingTo(new BigDecimal("150"));
    }

    @Test
    void shouldAcceptArrivalKmGreaterThanTheLastRecorded() {
        stubUserAndVehicle();
        stubSaveEchoesArgument();
        stubLastOrder(new BigDecimal("120"));

        ServiceOrder saved = service.save(request(new BigDecimal("150"), RETURN));

        assertThat(saved.getArrivalKm()).isEqualByComparingTo(new BigDecimal("150"));
    }

    @Test
    void shouldRejectArrivalKmLowerThanTheLastRecorded() {
        stubUserAndVehicle();
        stubLastOrder(new BigDecimal("300"));
        ServiceOrderRequestDTO dto = request(new BigDecimal("150"), RETURN);

        assertThatThrownBy(() -> service.save(dto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Km cannot be less than the last recorded");
        verify(repository, never()).save(any(ServiceOrder.class));
    }

    @Test
    void shouldRejectUserWithoutTheRequiredCnh() {
        user = TestData.user(1L, UserStatus.DISPONIVEL, CnhType.A);
        vehicle = TestData.vehicle(2L, "US01", VehicleStatus.DISPONIVEL, CnhType.B);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(vehicleRepository.findById(2L)).thenReturn(Optional.of(vehicle));
        ServiceOrderRequestDTO dto = request(null, null);

        assertThatThrownBy(() -> service.save(dto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("User does not have the required CNH for this vehicle.");
    }

    @Test
    void shouldRejectServiceOrderForMissingUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());
        ServiceOrderRequestDTO dto = request(null, null);

        assertThatThrownBy(() -> service.save(dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("User not found.");
    }

    @Test
    void shouldRejectServiceOrderForMissingVehicle() {
        user = TestData.user(1L, UserStatus.DISPONIVEL, CnhType.B);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(vehicleRepository.findById(2L)).thenReturn(Optional.empty());
        ServiceOrderRequestDTO dto = request(null, null);

        assertThatThrownBy(() -> service.save(dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Vehicle not found.");
    }

    private ServiceOrder stubOpenOrder(Double vehicleKm) {
        user = TestData.user(1L, UserStatus.EM_CAMPO, CnhType.B);
        vehicle = TestData.vehicle(2L, "US01", VehicleStatus.EM_USO, CnhType.B);
        vehicle.setKm(vehicleKm);
        ServiceOrder order = TestData.order(5L, vehicle, user, new BigDecimal("100"), null);
        when(repository.findById(5L)).thenReturn(Optional.of(order));
        return order;
    }

    private void verifyReleasedAfterUpdate() {
        assertThat(vehicle.getVehicleStatus()).isEqualTo(VehicleStatus.DISPONIVEL);
        assertThat(user.getUserStatus()).isEqualTo(UserStatus.DISPONIVEL);
        verify(vehicleRepository).save(vehicle);
        verify(userRepository).save(user);
        verify(vehicleService).updateCurrentKm(2L);
    }

    @Test
    void shouldCloseServiceOrderAndReleaseUserAndVehicle() {
        ServiceOrder order = stubOpenOrder(null);
        when(repository.save(order)).thenReturn(order);

        ServiceOrder updated = service.update(5L, request(new BigDecimal("200"), RETURN));

        assertThat(updated.getArrivalKm()).isEqualByComparingTo(new BigDecimal("200"));
        assertThat(updated.getReturnDate()).isEqualTo(RETURN);
        verifyReleasedAfterUpdate();
    }

    @Test
    void shouldReleaseWithoutChangingArrivalDataWhenNothingIsInformed() {
        ServiceOrder order = stubOpenOrder(150.0);
        when(repository.save(order)).thenReturn(order);

        ServiceOrder updated = service.update(5L, request(null, null));

        assertThat(updated.getArrivalKm()).isNull();
        assertThat(updated.getReturnDate()).isNull();
        verifyReleasedAfterUpdate();
    }

    @Test
    void shouldNotChangeArrivalDataWithoutReturnDate() {
        ServiceOrder order = stubOpenOrder(150.0);
        when(repository.save(order)).thenReturn(order);

        ServiceOrder updated = service.update(5L, request(new BigDecimal("200"), null));

        assertThat(updated.getArrivalKm()).isNull();
        verifyReleasedAfterUpdate();
    }

    @Test
    void shouldNotReduceTheVehicleKm() {
        stubOpenOrder(150.0);
        ServiceOrderRequestDTO dto = request(new BigDecimal("100"), RETURN);

        assertThatThrownBy(() -> service.update(5L, dto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Cannot reduce vehicle km. Current value: 150.0");
        verify(repository, never()).save(any(ServiceOrder.class));
    }

    @Test
    void shouldNotUpdateMissingServiceOrder() {
        ServiceOrderRequestDTO dto = request(null, null);
        when(repository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(5L, dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Service order not found.");
    }

    @Test
    void shouldFindServiceOrderById() {
        ServiceOrder order = TestData.order(5L, null, null, BigDecimal.ZERO, null);
        when(repository.findById(5L)).thenReturn(Optional.of(order));

        assertThat(service.findById(5L)).isSameAs(order);
    }

    @Test
    void shouldListServiceOrders() {
        ServiceOrder order = TestData.order(5L, null, null, BigDecimal.ZERO, null);
        when(repository.findAll()).thenReturn(List.of(order));

        assertThat(service.listAll()).containsExactly(order);
    }

    @Test
    void shouldFindServiceOrdersOfAUser() {
        ServiceOrder order = TestData.order(5L, null, null, BigDecimal.ZERO, null);
        when(repository.findByUserIdOrderByDepartureDateDesc(1L)).thenReturn(List.of(order));

        assertThat(service.findByUserId(1L)).containsExactly(order);
    }

    @Test
    void shouldFindServiceOrdersOfAMonth() {
        ServiceOrder order = TestData.order(5L, null, null, BigDecimal.ZERO, null);
        LocalDateTime start = LocalDateTime.of(2026, 4, 1, 0, 0);
        when(repository.findByPeriod(start, start.plusMonths(1))).thenReturn(List.of(order));

        assertThat(service.findByMonthAndYear(4, 2026)).containsExactly(order);
    }

    @Test
    void shouldFindServiceOrdersOfAnInterval() {
        ServiceOrder order = TestData.order(5L, null, null, BigDecimal.ZERO, null);
        LocalDateTime start = LocalDateTime.of(2026, 4, 1, 0, 0);
        LocalDateTime end = LocalDateTime.of(2026, 4, 30, 23, 59, 59);
        when(repository.findByPeriod(start, end)).thenReturn(List.of(order));

        List<ServiceOrder> result = service.findByInterval(LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 30));

        assertThat(result).containsExactly(order);
    }

    @Test
    void shouldCountServiceOrdersOfAnInterval() {
        LocalDate startDate = LocalDate.of(2026, 4, 1);
        LocalDate endDate = LocalDate.of(2026, 4, 30);
        when(repository.countByDepartureDateBetween(startDate.atStartOfDay(), endDate.atTime(LocalTime.MAX)))
                .thenReturn(3L);

        assertThat(service.countServiceOrdersByDateInterval(startDate, endDate)).isEqualTo(3L);
    }

    @Test
    void shouldDeleteServiceOrder() {
        service.delete(5L);

        verify(repository).deleteById(5L);
    }
}
