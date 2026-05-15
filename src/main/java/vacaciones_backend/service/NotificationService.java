package vacaciones_backend.service;

import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class NotificationService {
    // La llave del mapa será "cia-tip-mae" para ser única
    private final Map<String, SseEmitter> emitters = new ConcurrentHashMap<>();

    public SseEmitter subscribe(String cia, String tip, String mae) {
        String key = cia + "-" + tip + "-" + mae;
        SseEmitter emitter = new SseEmitter(Long.MAX_VALUE);

        this.emitters.put(key, emitter);
        emitter.onCompletion(() -> this.emitters.remove(key));
        emitter.onTimeout(() -> this.emitters.remove(key));

        return emitter;
    }

    public void notifyUser(String cia, String tip, String mae, Object message) {
        String key = cia + "-" + tip + "-" + mae;
        if (emitters.containsKey(key)) {
            try {
                emitters.get(key).send(SseEmitter.event().data(message));
            } catch (Exception e) {
                emitters.remove(key);
            }
        }
    }

    public void notifyAdmins(Object message) {
        emitters.values().forEach(emitter -> {
            try {
                emitter.send(SseEmitter.event().data(message));
            } catch (Exception e) {}
        });
    }
}