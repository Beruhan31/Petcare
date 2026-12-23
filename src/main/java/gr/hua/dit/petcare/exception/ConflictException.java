package gr.hua.dit.petcare.exception;

// 409: το αίτημα είναι σωστό αλλά παραβιάζει κάποιον κανόνα.
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
