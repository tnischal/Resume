package dev.nischal.portfolio.project1.entity;

/** Anything stored with a numeric primary key. Lets the DAO layer track inserts and updates generically. */
public interface Identifiable {
    Long getId();
}
