package de.sdlc.lodestar.handoff;

public record DeliveryResult(Outcome outcome, String receiptJson, String detail) {

    public DeliveryResult {
        if (outcome == null) {
            throw new IllegalArgumentException("Delivery outcome is required");
        }
        if ((outcome == Outcome.ACCEPTED || outcome == Outcome.DUPLICATE)
                && (receiptJson == null || receiptJson.isBlank())) {
            throw new IllegalArgumentException("Accepted delivery requires a validated receipt");
        }
        if ((outcome == Outcome.REJECTED || outcome == Outcome.RETRY || outcome == Outcome.INVALID_RECEIPT)
                && (detail == null || detail.isBlank())) {
            throw new IllegalArgumentException("Unsuccessful delivery requires a detail");
        }
    }

    public enum Outcome {
        ACCEPTED,
        DUPLICATE,
        REJECTED,
        RETRY,
        INVALID_RECEIPT
    }

    public static DeliveryResult accepted(String receiptJson) {
        return new DeliveryResult(Outcome.ACCEPTED, receiptJson, null);
    }

    public static DeliveryResult duplicate(String receiptJson) {
        return new DeliveryResult(Outcome.DUPLICATE, receiptJson, null);
    }

    public static DeliveryResult rejected(String receiptJson, String detail) {
        return new DeliveryResult(Outcome.REJECTED, receiptJson, detail);
    }

    public static DeliveryResult retry(String detail) {
        return new DeliveryResult(Outcome.RETRY, null, detail);
    }

    public static DeliveryResult invalidReceipt(String detail) {
        return new DeliveryResult(Outcome.INVALID_RECEIPT, null, detail);
    }
}
