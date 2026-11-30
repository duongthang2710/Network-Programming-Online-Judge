package vn.edu.ptit.npoj.application.mixed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.application.network.NetworkChallenge;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.domain.attempt.NetworkAttemptRepository;
import vn.edu.ptit.npoj.domain.attempt.ReusableNetworkChallenge;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

class MixedWorkflowCoordinatorTest {
    private final NetworkJudge judge = mock(NetworkJudge.class);
    private final NetworkAttemptRepository repository = mock(NetworkAttemptRepository.class);
    private final Instant now = Instant.parse("2026-12-01T00:00:00Z");
    private final MixedWorkflowCoordinator coordinator = new MixedWorkflowCoordinator(
            judge, repository, Clock.fixed(now, ZoneOffset.UTC));

    @Test
    void correlatesPrimarySecondaryAndOrderPhases() {
        when(judge.begin("B21DCCN001", "Ab3dE7xY", ProtocolType.MIXED))
                .thenReturn(new NetworkChallenge(UUID.randomUUID(), "Rq3dE7xY",
                        "RMI_UDP|P12345|SKU321|SALE908172", ProtocolType.MIXED));
        when(repository.findReusableChallengeByRequestId("Rq3dE7xY", ProtocolType.MIXED, now))
                .thenReturn(Optional.of(new ReusableNetworkChallenge(UUID.randomUUID(), "Rq3dE7xY",
                        "RMI_UDP|P12345|SKU321|SALE908172", ProtocolType.MIXED)));

        var product = coordinator.start("B21DCCN001", "Ab3dE7xY");
        String discountCode = coordinator.exchange(product.getRequestId(), product.getId(), product.getCode(), "UDP");
        assertThat(discountCode).isEqualTo("SALE908172");
        product.setDiscountCode(discountCode);
        product.setDiscount(discountCode.chars().filter(Character::isDigit).map(value -> value - '0').sum());
        coordinator.order(product);
        verify(judge).submitCorrelated("B21DCCN001", "Ab3dE7xY", "Rq3dE7xY", "27", ProtocolType.MIXED);
    }

    @Test
    void rejectsTransportSwitchOrProductTampering() {
        when(repository.findReusableChallengeByRequestId("Rq3dE7xY", ProtocolType.MIXED, now))
                .thenReturn(Optional.of(new ReusableNetworkChallenge(UUID.randomUUID(), "Rq3dE7xY",
                        "RMI_TCP|P12345|SKU321|SALE1", ProtocolType.MIXED)));
        assertThatThrownBy(() -> coordinator.exchange("Rq3dE7xY", "P99999", "SKU321", "UDP"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
