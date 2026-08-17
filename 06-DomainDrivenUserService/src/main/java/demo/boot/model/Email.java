package demo.boot.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

// Value Object - Email:

@Embeddable
public class Email {

	 @Column(name = "email") 
    private String value;

    protected Email() {}

    @JsonCreator
    public Email(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }
}