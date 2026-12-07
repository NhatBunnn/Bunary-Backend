package com.bunary.vocab.pet.model;

public enum PetState {
    FULL("No bụng"),
    NORMAL("Bình thường"),
    PECKISH("Hơi đói"),
    HUNGRY("Đói"),
    HIBERNATING("Ngủ đông");

    private final String label;

    PetState(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
