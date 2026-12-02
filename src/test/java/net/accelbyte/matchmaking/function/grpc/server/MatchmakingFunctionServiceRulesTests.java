// Copyright (c) 2026 AccelByte Inc. All Rights Reserved.
// This is licensed software from AccelByte Inc, for limitations
// and restrictions contact your company contract manager.

package net.accelbyte.matchmaking.function.grpc.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.context.Scope;
import io.opentelemetry.sdk.testing.junit5.OpenTelemetryExtension;
import net.accelbyte.matchmaking.function.grpc.server.observability.Obs;
import net.accelbyte.matchmakingv2.matchfunction.MakeMatchesRequest;
import net.accelbyte.matchmakingv2.matchfunction.MatchResponse;
import net.accelbyte.matchmakingv2.matchfunction.Rules;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockito.ArgumentCaptor;
import org.slf4j.LoggerFactory;

/**
 * Rules the caller sends that cannot be used are returned as INVALID_ARGUMENT and logged once at
 * WARN, without marking the span as an error: the app worked as designed.
 */
public class MatchmakingFunctionServiceRulesTests {

    @RegisterExtension
    static final OpenTelemetryExtension otel = OpenTelemetryExtension.create();

    private final Logger log = (Logger) LoggerFactory.getLogger(MatchmakingFunctionService.class);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();

    @BeforeEach
    void captureLogs() {
        logs.start();
        log.addAppender(logs);
    }

    @AfterEach
    void stopCapturing() {
        log.detachAppender(logs);
    }

    @Test
    void shipCountMinAboveMaxIsInvalidArgument() {
        assertRejected("{\"shipCountMin\":3,\"shipCountMax\":2}", "ShipCountMax is less than ShipCountMin");
    }

    @Test
    void unparsableRulesAreInvalidArgument() {
        assertRejected("{not json", "Invalid rules JSON format");
    }

    @SuppressWarnings("unchecked")
    private void assertRejected(String rulesJson, String reason) {
        StreamObserver<MatchResponse> responseObserver = mock(StreamObserver.class);
        MakeMatchesRequest request = MakeMatchesRequest.newBuilder()
                .setParameters(MakeMatchesRequest.MakeMatchesParameters.newBuilder()
                        .setRules(Rules.newBuilder().setJson(rulesJson)))
                .build();

        // The agent's SERVER span stands in for the span the outcome is recorded on.
        Span span = Obs.startSpan("MatchFunction/MakeMatches");
        try (Scope scope = span.makeCurrent()) {
            new MatchmakingFunctionService().makeMatches(responseObserver).onNext(request);
        } finally {
            span.end();
        }

        ArgumentCaptor<Throwable> error = ArgumentCaptor.forClass(Throwable.class);
        verify(responseObserver).onError(error.capture());
        verify(responseObserver, never()).onNext(any());
        Status status = Status.fromThrowable(error.getValue());
        assertEquals(Status.Code.INVALID_ARGUMENT, status.getCode());
        assertEquals(reason, status.getDescription());

        assertEquals(StatusCode.UNSET, otel.getSpans().get(0).getStatus().getStatusCode());
        assertEquals(0, logs.list.stream().filter(line -> line.getLevel() == Level.ERROR).count());
        assertEquals(1, logs.list.stream().filter(line -> line.getLevel() == Level.WARN).count());
    }
}
