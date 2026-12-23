package gr.hua.dit.petcare.exception;

// 400: τα στοιχεία που έστειλε ο χρήστης δεν είναι σωστά.
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
