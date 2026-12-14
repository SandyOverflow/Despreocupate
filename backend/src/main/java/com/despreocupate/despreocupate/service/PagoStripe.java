package com.despreocupate.despreocupate.service;

import com.stripe.StripeClient;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.checkout.Session;
import com.stripe.param.RefundCreateParams;
import com.stripe.param.checkout.SessionCreateParams;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// Conexión con Stripe. Claves en variables de entorno (el repositorio es público)
@Component
public class PagoStripe {

    private final String claveSecreta;
    private final String secretoWebhook;
    private StripeClient cliente;

    public PagoStripe(
            @Value("${stripe.clave-secreta:}") String claveSecreta,
            @Value("${stripe.secreto-webhook:}") String secretoWebhook
    ) {
        this.claveSecreta = claveSecreta;
        this.secretoWebhook = secretoWebhook;
    }

    public boolean estaConfigurado() {
        return claveSecreta != null && !claveSecreta.isBlank();
    }

    private StripeClient cliente() {
        if (!estaConfigurado()) {
            throw new IllegalStateException("El pago con tarjeta no está configurado (falta la variable STRIPE_SECRET_KEY).");
        }
        if (cliente == null) {
            cliente = new StripeClient(claveSecreta);
        }
        return cliente;
    }

    // Crear la página de pago
    public Session crearSesion(SessionCreateParams parametros) throws StripeException {
        return cliente().v1().checkout().sessions().create(parametros);
    }

    // Estado de una sesión de pago
    public Session obtenerSesion(String idSesion) throws StripeException {
        return cliente().v1().checkout().sessions().retrieve(idSesion);
    }

    // Devolver el dinero
    public void devolverPago(String idPaymentIntent) throws StripeException {
        cliente().v1().refunds().create(
                RefundCreateParams.builder().setPaymentIntent(idPaymentIntent).build());
    }

    // Comprobar la firma del webhook
    public Event leerEvento(String cuerpo, String firma) throws SignatureVerificationException {
        if (secretoWebhook == null || secretoWebhook.isBlank()) {
            throw new IllegalStateException("Los avisos de Stripe no están configurados (falta la variable STRIPE_WEBHOOK_SECRET).");
        }
        return cliente().constructEvent(cuerpo, firma, secretoWebhook);
    }
}
