// Name: Menura Panditharathna | RGU ID: 2522800
package wildliferescue.model;

public class Mammal extends Animal {

    public Mammal(String species) {
        super(species);
    }

    @Override
    public AnimalCategory getCategory() {
        return AnimalCategory.MAMMAL;
    }

    @Override
    public String getRequiredSkill() {
        return "Mammal handling";
    }
}
