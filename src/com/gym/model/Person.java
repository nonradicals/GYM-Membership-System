package com.gym.model;

public abstract class Person {
    private final String id;
    private String name;
    private String email;
    private String contactNumber;

    protected Person(String id, String name, String email, String contactNumber) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.contactNumber = contactNumber;
    }

    protected void updateContactDetails(String name, String email, String contactNumber) {
        this.name = name;
        this.email = email;
        this.contactNumber = contactNumber;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getContactNumber() { return contactNumber; }

    public abstract String getRole();

    @Override
    public String toString() { return name + " (" + id + ")"; }
}
