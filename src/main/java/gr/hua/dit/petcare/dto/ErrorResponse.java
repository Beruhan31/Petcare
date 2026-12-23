package gr.hua.dit.petcare.dto;

public record ErrorResponse(int status, String error, String message) {
}
