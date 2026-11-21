package com.example.AtlazDB.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.example.AtlazDB.enums.CnhType;
import com.example.AtlazDB.enums.OccurrenceType;
import com.example.AtlazDB.enums.Profile;
import com.example.AtlazDB.enums.UserStatus;
import com.example.AtlazDB.enums.VehicleStatus;
import com.example.AtlazDB.model.City;
import com.example.AtlazDB.model.Model;
import com.example.AtlazDB.model.Refueling;
import com.example.AtlazDB.model.ServiceOrder;
import com.example.AtlazDB.model.User;
import com.example.AtlazDB.model.Vehicle;
import com.example.AtlazDB.support.TestData;

class DtoMappingTest {

    @Test
    void shouldMapCity() {
        City city = TestData.city(1L);

        CityResponseDTO dto = new CityResponseDTO(city);

        assertThat(dto.id()).isEqualTo(1L);
        assertThat(dto.nome()).isEqualTo(city.getName());
        assertThat(dto.uf()).isEqualTo("SP");
    }

    @Test
    void shouldMapModel() {
        Model model = TestData.model(2L);

        ModelResponseDTO dto = new ModelResponseDTO(model);

        assertThat(dto.id()).isEqualTo(2L);
        assertThat(dto.modelName()).isEqualTo("Prisma");
        assertThat(dto.brandName()).isEqualTo("Chevrolet");
    }

    @Test
    void shouldMapServiceOrder() {
        ServiceOrder order = TestData.order(3L, null, null, new BigDecimal("10"), new BigDecimal("20"));
        order.setJustification("Reason");
        order.setDepartureDate(LocalDateTime.of(2026, 4, 2, 8, 0, 1));

        ServiceOrderResponseDTO dto = new ServiceOrderResponseDTO(order);

        assertThat(dto.id()).isEqualTo(3L);
        assertThat(dto.serviceType()).isEqualTo(OccurrenceType.ADMINISTRATIVO);
        assertThat(dto.justification()).isEqualTo("Reason");
        assertThat(dto.departureKm()).isEqualByComparingTo(new BigDecimal("10"));
        assertThat(dto.arrivalKm()).isEqualByComparingTo(new BigDecimal("20"));
        assertThat(dto.departureDate()).isEqualTo(LocalDateTime.of(2026, 4, 2, 8, 0, 1));
        assertThat(dto.returnDate()).isNull();
    }

    @Test
    void shouldMapRefueling() {
        Refueling refueling = TestData.refueling(4L, null, BigDecimal.TEN);

        RefuelingResponseDTO dto = RefuelingResponseDTO.fromEntity(refueling);

        assertThat(dto.getId()).isEqualTo(4L);
        assertThat(dto.getLiters()).isEqualByComparingTo(BigDecimal.TEN);
        assertThat(dto.getValue()).isEqualByComparingTo(new BigDecimal("50"));
        assertThat(dto.getReceiptNumber()).isEqualTo("NF-4");
        assertThat(dto.getDate()).isNull();
    }

    @Test
    void shouldMapUser() {
        User user = TestData.user(5L, UserStatus.EM_CAMPO, CnhType.B, CnhType.C);

        UserResponseDTO dto = new UserResponseDTO(user);

        assertThat(dto.id()).isEqualTo(5L);
        assertThat(dto.registrationNumber()).isEqualTo("000001");
        assertThat(dto.profile()).isEqualTo(Profile.TECNICO);
        assertThat(dto.userStatus()).isEqualTo(UserStatus.EM_CAMPO);
        assertThat(dto.cnhTypes()).containsExactlyInAnyOrder(CnhType.B, CnhType.C);
    }

    @Test
    void shouldMapVehicle() {
        Vehicle vehicle = TestData.vehicle(6L, "US06", VehicleStatus.MANUTENCAO, CnhType.D);

        VehicleResponseDTO dto = new VehicleResponseDTO(vehicle);

        assertThat(dto.id()).isEqualTo(6L);
        assertThat(dto.prefix()).isEqualTo("US06");
        assertThat(dto.model()).isEqualTo("Prisma");
        assertThat(dto.brand()).isEqualTo("Chevrolet");
        assertThat(dto.modelId()).isEqualTo(1L);
        assertThat(dto.status()).isEqualTo(VehicleStatus.MANUTENCAO);
        assertThat(dto.tipoCnhNecessaria()).isEqualTo(CnhType.D);
    }

    @Test
    void shouldBuildTheNestedDashboardRecords() {
        DashboardResponseDTO.VehicleKm vehicleKm = new DashboardResponseDTO.VehicleKm("US01", 1500);
        LoginResponseDTO login = new LoginResponseDTO(1L, "ADMIN", "Admin");
        ErrorResponseDTO error = new ErrorResponseDTO(404, "Missing");

        assertThat(vehicleKm.prefix()).isEqualTo("US01");
        assertThat(vehicleKm.km()).isEqualTo(1500);
        assertThat(login.profile()).isEqualTo("ADMIN");
        assertThat(error.status()).isEqualTo(404);
    }
}
