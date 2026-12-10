package wildliferescue.model;

public class Bird extends Animal {

    public Bird(String species) {
        super(species);
    }

    @Override
    public AnimalCategory getCategory() {
        return AnimalCategory.BIRD;
    }

    @Override
    public String getRequiredSkill() {
        return "Bird handling";
    }

    @Override
    public String getHandlingAdvice() {
        return "Keep in a dark, ventilated box. Avoid holding the wings.";
    }
}
