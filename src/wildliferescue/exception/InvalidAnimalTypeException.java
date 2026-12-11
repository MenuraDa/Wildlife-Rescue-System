package wildliferescue.exception;

// Animal type is not Bird, Reptile or Mammal
public class InvalidAnimalTypeException extends RescueSystemException {
    public InvalidAnimalTypeException(String message) {
        super(message);
    }
}
