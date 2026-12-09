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

/**
 * Conexión con Stripe (en modo de prueba).
 *
 * Las claves se leen de variables de entorno (STRIPE_SECRET_KEY y STRIPE_WEBHOOK_SECRET)
 * y nunca se escriben en el código, porque el repositorio es público.
 * Está en una clase aparte para que PagoService se pueda probar sin conectarse a Stripe.
 */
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

    // Crea la página de pago de Stripe (Checkout) y devuelve la sesión con su URL
    public Session crearSesion(SessionCreateParams parametros) throws StripeException {
        return cliente().v1().checkout().sessions().create(parametros);
    }

    // Pide a Stripe el estado actual de una sesión de pago
    public Session obtenerSesion(String idSesion) throws StripeException {
        return cliente().v1().checkout().sessions().retrieve(idSesion);
    }

    // Devuelve el dinero de un pago (se usa si la hora se ha ocupado mientras el paciente pagaba)
    public void devolverPago(String idPaymentIntent) throws StripeException {
        cliente().v1().refunds().create(
                RefundCreateParams.builder().setPaymentIntent(idPaymentIntent).build());
    }

    // Comprueba la firma del aviso (webhook) para saber que de verdad lo envía Stripe
    public Event leerEvento(String cuerpo, String firma) throws SignatureVerificationException {
        if (secretoWebhook == null || secretoWebhook.isBlank()) {
            throw new IllegalStateException("Los avisos de Stripe no están configurados (falta la variable STRIPE_WEBHOOK_SECRET).");
        }
        return cliente().constructEvent(cuerpo, firma, secretoWebhook);
    }
}
