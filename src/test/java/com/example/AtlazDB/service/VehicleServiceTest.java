package com.example.AtlazDB.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.AtlazDB.dto.VehicleRequestDTO;
import com.example.AtlazDB.dto.VehicleResponseDTO;
import com.example.AtlazDB.enums.CnhType;
import com.example.AtlazDB.enums.FuelType;
import com.example.AtlazDB.enums.UserStatus;
import com.example.AtlazDB.enums.VehicleStatus;
import com.example.AtlazDB.enums.VehicleType;
import com.example.AtlazDB.model.Refueling;
import com.example.AtlazDB.model.ServiceOrder;
import com.example.AtlazDB.model.User;
import com.example.AtlazDB.model.Vehicle;
import com.example.AtlazDB.repository.ModelRepository;
import com.example.AtlazDB.repository.RefuelingRepository;
import com.example.AtlazDB.repository.ServiceOrderRepository;
import com.example.AtlazDB.repository.UserRepository;
import com.example.AtlazDB.repository.VehicleRepository;
import com.example.AtlazDB.support.TestData;

@ExtendWith(MockitoExtension.class)
class VehicleServiceTest {

    private static final String VEHICLE_NOT_FOUND = "Vehicle not found.";
    private static final String MODEL_NOT_FOUND = "Model not found.";
    private static final String NEW_PREFIX = "NEW01";
    private static final String PREFIX_ONE = "US01";

    @Mock
    private VehicleRepository repository;

    @Mock
    private ModelRepository modelRepository;

    @Mock
    private ServiceOrderRepository serviceOrderRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefuelingRepository refuelingRepository;

    @InjectMocks
    private VehicleService service;

    private Vehicle existingVehicle() {
        Vehicle vehicle = TestData.vehicle(1L, PREFIX_ONE, VehicleStatus.DISPONIVEL, CnhType.B);
        when(repository.findById(1L)).thenReturn(Optional.of(vehicle));
        return vehicle;
    }

    private static VehicleRequestDTO fullRequest(VehicleStatus status) {
        VehicleRequestDTO dto = new VehicleRequestDTO();
        dto.setPrefix(NEW_PREFIX);
        dto.setType(VehicleType.PASSEIO);
        dto.setModelId(1L);
        dto.setFuelType(FuelType.ETANOL);
        dto.setKm(500.5);
        dto.setStatus(status);
        dto.setTipoCnhNecessaria(CnhType.D);
        dto.setKmTrocaOleo(20000.0);
        return dto;
    }

    private static VehicleRequestDTO minimalRequest() {
        VehicleRequestDTO dto = new VehicleRequestDTO();
        dto.setPrefix(NEW_PREFIX);
        dto.setType(VehicleType.PASSEIO);
        dto.setModelId(1L);
        dto.setFuelType(FuelType.ETANOL);
        return dto;
    }

    @Test
    void shouldListOnlyAvailableVehiclesCompatibleWithTheUserCnh() {
        User user = TestData.user(5L, UserStatus.DISPONIVEL, CnhType.B);
        Vehicle compatible = TestData.vehicle(1L, PREFIX_ONE, VehicleStatus.DISPONIVEL, CnhType.B);
        Vehicle inUse = TestData.vehicle(2L, "US02", VehicleStatus.EM_USO, CnhType.B);
        Vehicle incompatible = TestData.vehicle(3L, "US03", VehicleStatus.DISPONIVEL, CnhType.D);
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(repository.findAll()).thenReturn(List.of(compatible, inUse, incompatible));

        List<VehicleResponseDTO> result = service.findAvailableVehiclesByUser(5L);

        assertThat(result).extracting(VehicleResponseDTO::prefix).containsExactly(PREFIX_ONE);
    }

    @Test
    void shouldFailToListAvailableVehiclesForMissingUser() {
        when(userRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findAvailableVehiclesByUser(5L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("User not found.");
    }

    @Test
    void shouldListAllVehicles() {
        Vehicle vehicle = TestData.vehicle(1L, PREFIX_ONE, VehicleStatus.DISPONIVEL, CnhType.B);
        when(repository.findAll()).thenReturn(List.of(vehicle));

        List<VehicleResponseDTO> result = service.listAll();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).brand()).isEqualTo("Chevrolet");
    }

    @Test
    void shouldFindVehicleById() {
        existingVehicle();

        VehicleResponseDTO result = service.findById(1L);

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.model()).isEqualTo("Prisma");
    }

    @Test
    void shouldFailWhenVehicleDoesNotExist() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(1L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage(VEHICLE_NOT_FOUND);
    }

    @Test
    void shouldSaveVehicleWithDefaultValues() {
        when(modelRepository.findById(1L)).thenReturn(Optional.of(TestData.model(1L)));
        when(repository.save(any(Vehicle.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VehicleResponseDTO saved = service.save(minimalRequest());

        assertThat(saved.status()).isEqualTo(VehicleStatus.DISPONIVEL);
        assertThat(saved.tipoCnhNecessaria()).isEqualTo(CnhType.B);
        assertThat(saved.km()).isEqualTo(0.0);
        assertThat(saved.kmTrocaOleo()).isEqualByComparingTo(new BigDecimal("10000"));
    }

    @Test
    void shouldSaveVehicleWithInformedValues() {
        when(modelRepository.findById(1L)).thenReturn(Optional.of(TestData.model(1L)));
        when(repository.save(any(Vehicle.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VehicleResponseDTO saved = service.save(fullRequest(VehicleStatus.MANUTENCAO));

        assertThat(saved.prefix()).isEqualTo(NEW_PREFIX);
        assertThat(saved.status()).isEqualTo(VehicleStatus.MANUTENCAO);
        assertThat(saved.tipoCnhNecessaria()).isEqualTo(CnhType.D);
        assertThat(saved.km()).isEqualTo(500.5);
        assertThat(saved.kmTrocaOleo()).isEqualByComparingTo(new BigDecimal("20000"));
    }

    @Test
    void shouldNotSaveVehicleWithMissingModel() {
        VehicleRequestDTO dto = minimalRequest();
        when(modelRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.save(dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage(MODEL_NOT_FOUND);
    }

    @Test
    void shouldUpdateVehicleWithAllInformedValues() {
        Vehicle vehicle = existingVehicle();
        when(modelRepository.findById(1L)).thenReturn(Optional.of(TestData.model(1L)));
        when(repository.save(vehicle)).thenReturn(vehicle);

        VehicleResponseDTO updated = service.update(1L, fullRequest(VehicleStatus.MANUTENCAO));

        assertThat(updated.prefix()).isEqualTo(NEW_PREFIX);
        assertThat(updated.status()).isEqualTo(VehicleStatus.MANUTENCAO);
        assertThat(updated.km()).isEqualTo(500.5);
        assertThat(updated.tipoCnhNecessaria()).isEqualTo(CnhType.D);
        assertThat(updated.fuelType()).isEqualTo(FuelType.ETANOL);
    }

    @Test
    void shouldUpdateVehicleKeepingValuesThatWereNotInformed() {
        Vehicle vehicle = existingVehicle();
        when(modelRepository.findById(1L)).thenReturn(Optional.of(TestData.model(1L)));
        when(repository.save(vehicle)).thenReturn(vehicle);

        VehicleResponseDTO updated = service.update(1L, minimalRequest());

        assertThat(updated.prefix()).isEqualTo(NEW_PREFIX);
        assertThat(updated.status()).isEqualTo(VehicleStatus.DISPONIVEL);
        assertThat(updated.km()).isEqualTo(100.0);
        assertThat(updated.tipoCnhNecessaria()).isEqualTo(CnhType.B);
    }

    @Test
    void shouldDeactivateVehicleWithoutOpenServiceOrder() {
        Vehicle vehicle = existingVehicle();
        when(modelRepository.findById(1L)).thenReturn(Optional.of(TestData.model(1L)));
        when(serviceOrderRepository.existsByVehicleIdAndReturnDateIsNull(1L)).thenReturn(false);
        when(repository.save(vehicle)).thenReturn(vehicle);

        VehicleResponseDTO updated = service.update(1L, fullRequest(VehicleStatus.DESATIVADA));

        assertThat(updated.status()).isEqualTo(VehicleStatus.DESATIVADA);
    }

    @Test
    void shouldNotDeactivateVehicleWithOpenServiceOrder() {
        existingVehicle();
        VehicleRequestDTO dto = fullRequest(VehicleStatus.DESATIVADA);
        when(modelRepository.findById(1L)).thenReturn(Optional.of(TestData.model(1L)));
        when(serviceOrderRepository.existsByVehicleIdAndReturnDateIsNull(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(1L, dto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Ordem de Serviço em andamento");
        verify(repository, never()).save(any(Vehicle.class));
    }

    @Test
    void shouldNotUpdateMissingVehicle() {
        VehicleRequestDTO dto = minimalRequest();
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(1L, dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage(VEHICLE_NOT_FOUND);
    }

    @Test
    void shouldNotUpdateVehicleWithMissingModel() {
        existingVehicle();
        VehicleRequestDTO dto = minimalRequest();
        when(modelRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(1L, dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage(MODEL_NOT_FOUND);
    }

    @Test
    void shouldDeleteVehicle() {
        service.delete(1L);

        verify(repository).deleteById(1L);
    }

    @Test
    void shouldNotUpdateKmWhenThereIsNoCompletedServiceOrder() {
        when(serviceOrderRepository.findTopByVehicleIdAndReturnDateIsNotNullOrderByReturnDateDesc(1L))
                .thenReturn(null);

        service.updateCurrentKm(1L);

        verify(repository, never()).save(any(Vehicle.class));
    }

    @Test
    void shouldNotUpdateKmWhenTheLastServiceOrderHasNoArrivalKm() {
        ServiceOrder last = TestData.order(1L, null, null, BigDecimal.ZERO, null);
        when(serviceOrderRepository.findTopByVehicleIdAndReturnDateIsNotNullOrderByReturnDateDesc(1L))
                .thenReturn(last);

        service.updateCurrentKm(1L);

        verify(repository, never()).save(any(Vehicle.class));
    }

    @Test
    void shouldUpdateKmWithTheArrivalKmOfTheLastServiceOrder() {
        Vehicle vehicle = existingVehicle();
        ServiceOrder last = TestData.order(1L, vehicle, null, BigDecimal.ZERO, new BigDecimal("250"));
        when(serviceOrderRepository.findTopByVehicleIdAndReturnDateIsNotNullOrderByReturnDateDesc(1L))
                .thenReturn(last);

        service.updateCurrentKm(1L);

        assertThat(vehicle.getKm()).isEqualTo(250.0);
        verify(repository).save(vehicle);
    }

    @Test
    void shouldCalculateTheAverageConsumptionOfTheVehicle() {
        ServiceOrder order = TestData.order(1L, null, null, BigDecimal.ZERO, new BigDecimal("100"));
        Refueling refueling = TestData.refueling(1L, order, BigDecimal.TEN);
        when(refuelingRepository.findByVehicleId(1L)).thenReturn(List.of(refueling));

        assertThat(service.calculateAverageConsumption(1L)).isEqualTo(10.0);
    }

    @Test
    void shouldReturnZeroConsumptionWithoutRefuelings() {
        when(refuelingRepository.findByVehicleId(1L)).thenReturn(List.of());

        assertThat(service.calculateAverageConsumption(1L)).isEqualTo(0.0);
    }

    @Test
    void shouldUpdateTheOilChangeKm() {
        Vehicle vehicle = existingVehicle();
        when(repository.save(vehicle)).thenReturn(vehicle);

        VehicleResponseDTO result = service.atualizarKmTrocaOleo(1L, new BigDecimal("30000"));

        assertThat(result.kmTrocaOleo()).isEqualByComparingTo(new BigDecimal("30000"));
    }

    @Test
    void shouldNotUpdateTheOilChangeKmOfMissingVehicle() {
        BigDecimal km = new BigDecimal("30000");
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.atualizarKmTrocaOleo(1L, km))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
