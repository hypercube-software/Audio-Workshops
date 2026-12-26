package com.hypercube.mpm.api;

import com.hypercube.mpm.api.generated.RemoteControlApi;
import com.hypercube.mpm.api.generated.model.ErrorResponse;
import com.hypercube.mpm.api.generated.model.ServerStatus;
import com.hypercube.mpm.api.generated.model.StartServerRequest;
import com.hypercube.mpm.api.generated.model.SynthList;
import com.hypercube.mpm.app.RemoteAccessConflictException;
import com.hypercube.mpm.app.RemoteAccessService;
import com.hypercube.mpm.config.RemoteAccessSettingsService;
import com.hypercube.mpm.config.ServerSettings;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.ArrayList;
import java.util.function.Supplier;

/**
 * HTTP implementation of the contract generated from
 * {@code src/main/resources/openapi/mpm-remote-control-api.yaml}.
 */
@Slf4j
@Controller
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class RemoteControlApiController implements RemoteControlApi {
    private final RemoteAccessService remoteAccessService;
    private final RemoteAccessSettingsService settingsService;

    @Override
    public ResponseEntity<ServerStatus> getServerStatus() {
        return handle(() -> remoteAccessService.getStatus());
    }

    @Override
    public ResponseEntity<ServerStatus> startServer(StartServerRequest startServerRequest) {
        if (startServerRequest == null) {
            return badRequest("The start request is required");
        }
        if (startServerRequest.getSessionName() == null || startServerRequest.getSessionName()
                .isBlank()) {
            return badRequest("sessionName is required");
        }
        if (startServerRequest.getPassword() == null || startServerRequest.getPassword()
                .isBlank()) {
            return badRequest("password is required");
        }
        if (startServerRequest.getGrantedSynths() == null || startServerRequest.getGrantedSynths()
                .isEmpty()) {
            return badRequest("grantedSynths is required and must contain at least one synthesizer");
        }
        return handle(() -> {
            ServerSettings config = settingsService.getSettings()
                    .getServer()
                    .copy();
            if (startServerRequest.getMpmPort() != null) {
                config.setMpmPort(startServerRequest.getMpmPort());
            }
            if (startServerRequest.getMode() != null) {
                config.setMode(com.hypercube.mpm.config.ServerAccessMode.valueOf(startServerRequest.getMode()
                        .name()));
            }
            config.setSessionName(startServerRequest.getSessionName()
                    .trim());
            config.setPassword(startServerRequest.getPassword());
            // sonoBusUdpPort is derived from mpmPort + 2 and cannot be overridden.
            if (startServerRequest.getLaunchSonoBus() != null) {
                config.setLaunchSonoBus(startServerRequest.getLaunchSonoBus());
            }
            return remoteAccessService.startScoped(config, new ArrayList<>(startServerRequest.getGrantedSynths()));
        });
    }

    @Override
    public ResponseEntity<ServerStatus> stopServer() {
        return handle(remoteAccessService::stop);
    }

    @Override
    public ResponseEntity<SynthList> listSynths() {
        return handle(remoteAccessService::listSynths);
    }

    private <T> ResponseEntity<T> handle(Supplier<T> action) {
        try {
            return ResponseEntity.ok(action.get());
        } catch (RemoteAccessConflictException e) {
            log.warn("Remote control conflict: {}", e.getMessage());
            return errorResponse(HttpStatus.CONFLICT, "conflict", e.getMessage());
        } catch (IllegalArgumentException e) {
            log.warn("Invalid remote control request: {}", e.getMessage());
            return errorResponse(HttpStatus.BAD_REQUEST, "bad_request", e.getMessage());
        } catch (RuntimeException e) {
            log.error("Remote control API request failed", e);
            String message = e.getMessage() == null ? e.toString() : e.getMessage();
            return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "internal_error", message);
        }
    }

    private ResponseEntity<ServerStatus> badRequest(String message) {
        return errorResponse(HttpStatus.BAD_REQUEST, "bad_request", message);
    }

    @SuppressWarnings("unchecked")
    private <T> ResponseEntity<T> errorResponse(HttpStatus status, String code, String message) {
        ErrorResponse error = new ErrorResponse();
        error.setError(code);
        error.setMessage(message);
        return (ResponseEntity<T>) (ResponseEntity<?>) ResponseEntity.status(status)
                .body(error);
    }
}
