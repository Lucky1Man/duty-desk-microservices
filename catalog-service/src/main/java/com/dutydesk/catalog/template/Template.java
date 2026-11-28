package com.dutydesk.catalog.template;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.util.UUID;

/** A duty template. The version increases with every change and travels with the events. */
@Entity
@Table(name = "templates")
public class Template {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    private String description;

    @Version
    private Long version;

    protected Template() {
    }

    public Template(String name, String description) {
        this.id = UUID.randomUUID();
        this.name = name;
        this.description = description;
    }

    public void rename(String newName) {
        this.name = newName;
    }

    public void describe(String newDescription) {
        this.description = newDescription;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Long getVersion() {
        return version;
    }
}
