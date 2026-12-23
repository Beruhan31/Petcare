package gr.hua.dit.petcare.exception;

// 404: δεν υπάρχει ή δεν ανήκει στον χρήστη.
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
