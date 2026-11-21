package com.example.AtlazDB.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.AtlazDB.dto.DashboardResponseDTO;
import com.example.AtlazDB.enums.Profile;
import com.example.AtlazDB.enums.UserStatus;
import com.example.AtlazDB.enums.VehicleStatus;
import com.example.AtlazDB.model.Refueling;
import com.example.AtlazDB.model.ServiceOrder;
import com.example.AtlazDB.repository.RefuelingRepository;
import com.example.AtlazDB.repository.ServiceOrderRepository;
import com.example.AtlazDB.repository.UserRepository;
import com.example.AtlazDB.repository.VehicleRepository;
import com.example.AtlazDB.repository.projection.AtividadeProjection;
import com.example.AtlazDB.support.TestData;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    private static final String ACTIVITY_PREFIX = "US01";

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ServiceOrderRepository serviceOrderRepository;

    @Mock
    private RefuelingRepository refuelingRepository;

    @InjectMocks
    private DashboardService service;

    private static AtividadeProjection projection(long id, String type, String status) {
        AtividadeProjection projection = mock(AtividadeProjection.class);
        when(projection.getId()).thenReturn(id);
        when(projection.getTipo()).thenReturn(type);
        when(projection.getPrefixoViatura()).thenReturn(ACTIVITY_PREFIX);
        when(projection.getNomeTecnico()).thenReturn("Technician");
        when(projection.getDescricao()).thenReturn("Description");
        when(projection.getStatus()).thenReturn(status);
        when(projection.getCorStatus()).thenReturn("AMBER");
        return projection;
    }

    @Test
    void shouldBuildTheDashboardWithMetricsAndTodayActivities() {
        ServiceOrder order = TestData.order(1L, null, null, BigDecimal.ZERO, new BigDecimal("100"));
        Refueling refueling = TestData.refueling(1L, order, BigDecimal.TEN);
        when(vehicleRepository.countByVehicleStatus(VehicleStatus.EM_USO)).thenReturn(3);
        when(vehicleRepository.countByVehicleStatus(VehicleStatus.DISPONIVEL)).thenReturn(5);
        when(userRepository.countByProfileAndUserStatus(Profile.TECNICO, UserStatus.EM_CAMPO)).thenReturn(2L);
        when(refuelingRepository.findAll()).thenReturn(List.of(refueling));
        AtividadeProjection tripActivity = projection(1L, "DESLOCAMENTO", "EM ANDAMENTO");
        AtividadeProjection refuelingActivity = projection(2L, "ABASTECIMENTO", "CONCLUÍDO");
        when(serviceOrderRepository.findOrdensDeHoje()).thenReturn(List.of(tripActivity));
        when(refuelingRepository.findAbastecimentosDeHoje()).thenReturn(List.of(refuelingActivity));

        DashboardResponseDTO.DataContainer data = service.getDashboard().data();

        assertThat(data.metrics().activeVehicles()).isEqualTo(3);
        assertThat(data.metrics().totalVehicles()).isEqualTo(5);
        assertThat(data.metrics().techniciansInField()).isEqualTo(2);
        assertThat(data.metrics().averageConsum()).isEqualByComparingTo(new BigDecimal("10.0"));
        assertThat(data.metrics().todayExpense()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(data.vehicleKm()).isEmpty();
        assertThat(data.todayActivities()).extracting(DashboardResponseDTO.TodayActivity::type)
                .containsExactly("DESLOCAMENTO", "ABASTECIMENTO");
        assertThat(data.todayActivities().get(0).vehiclePrefix()).isEqualTo(ACTIVITY_PREFIX);
        assertThat(data.todayActivities().get(1).statusColor()).isEqualTo("AMBER");
    }

    @Test
    void shouldBuildAnEmptyDashboardWithoutData() {
        when(vehicleRepository.countByVehicleStatus(VehicleStatus.EM_USO)).thenReturn(0);
        when(vehicleRepository.countByVehicleStatus(VehicleStatus.DISPONIVEL)).thenReturn(0);
        when(userRepository.countByProfileAndUserStatus(Profile.TECNICO, UserStatus.EM_CAMPO)).thenReturn(0L);
        when(refuelingRepository.findAll()).thenReturn(List.of());
        when(serviceOrderRepository.findOrdensDeHoje()).thenReturn(List.of());
        when(refuelingRepository.findAbastecimentosDeHoje()).thenReturn(List.of());

        DashboardResponseDTO.DataContainer data = service.getDashboard().data();

        assertThat(data.metrics().averageConsum()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(data.todayActivities()).isEmpty();
    }
}
