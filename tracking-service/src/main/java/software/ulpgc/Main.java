package software.ulpgc;

import software.ulpgc.architecture.domain.RegisterPresenceUseCase;
import software.ulpgc.architecture.ports.in.DeviceReader;
import software.ulpgc.architecture.ports.out.EventPublisher;
import software.ulpgc.architecture.ports.out.EventSerializer;
import software.ulpgc.architecture.ports.processing.TrackingEventParser;
import software.ulpgc.infrastructure.TrackingEventSerializer;
import software.ulpgc.infrastructure.MockDeviceReader;
import software.ulpgc.infrastructure.ActiveMQEventPublisher;
import software.ulpgc.infrastructure.JsonTrackingEventParser;

public class Main {
    public static void main(String[] args) {
        DeviceReader reader = new MockDeviceReader(); // ¡Nuestra nueva ventana con formulario!
        TrackingEventParser parser = new JsonTrackingEventParser();
        EventSerializer serializer = new TrackingEventSerializer();

        EventPublisher publisher = new ActiveMQEventPublisher(
                "tcp://localhost:61616",
                "attendance.queue",
                serializer
        );

        RegisterPresenceUseCase useCase = new RegisterPresenceUseCase(reader, parser, publisher);

        // Al ejecutar, se abrirá la ventana gráfica.
        // El programa esperará a que rellenes los datos y hagas clic en Entrar o Salir.
        useCase.execute();

        System.out.println("¡Evento de asistencia procesado y enviado a ActiveMQ con éxito!");
        System.exit(0); // Cierra la aplicación por completo al terminar el envío
    }
}