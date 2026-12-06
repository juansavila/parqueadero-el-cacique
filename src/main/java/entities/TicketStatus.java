package entities;

// Estado del ticket. "code" es como se escribe en tickets.csv (formato obligatorio)
public enum TicketStatus {
    ACTIVE("ACTIVO"),
    CLOSED("CERRADO"),
    VOIDED("ANULADO");

    private final String code;

    TicketStatus(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static TicketStatus fromCode(String code) {
        for (TicketStatus status : values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        return null;
    }
}
