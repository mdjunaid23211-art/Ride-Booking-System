package com.ridebooking.ui;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;

/**
 * About Project Page summarizing PBL objectives, Java Collection Framework usage,
 * OOP architecture, and technology stack.
 */
public class AboutPanel extends JPanel {

    public AboutPanel() {
        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.BG_APP);
        setBorder(new EmptyBorder(20, 24, 20, 24));

        add(Theme.createPageHeader(
                "About Project",
                "Developed as a Semester Project-Based Learning (PBL) Desktop Application",
                null
        ), BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setOpaque(false);

        // Hero Banner Card
        Theme.RoundedPanel heroCard = new Theme.RoundedPanel(16, Theme.PRIMARY_SOFT, new java.awt.Color(191, 219, 254));
        heroCard.setLayout(new BorderLayout(0, 6));
        heroCard.setBorder(new EmptyBorder(18, 22, 18, 22));

        JLabel title = new JLabel("Ride Booking System Using Java Collection Framework");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Theme.PRIMARY_HOVER);

        JLabel desc = new JLabel("<html>A complete desktop Ride Booking & Fleet Dispatch application built with Java 17+, "
                + "Java Swing, OOP principles, and the Java Collection Framework — without external databases or paid APIs.</html>");
        desc.setFont(Theme.FONT_BODY);
        desc.setForeground(Theme.TEXT_PRIMARY);

        heroCard.add(title, BorderLayout.NORTH);
        heroCard.add(desc, BorderLayout.CENTER);
        content.add(heroCard, BorderLayout.NORTH);

        // Info Grid
        JPanel cardsGrid = new JPanel(new GridLayout(2, 2, 14, 14));
        cardsGrid.setOpaque(false);

        cardsGrid.add(createInfoCard("Project Objectives",
                "• Build a real-world, interactive desktop ride-booking application.\n"
                        + "• Demonstrate practical usage of ArrayList, HashMap, HashSet, Queue (LinkedList), and Comparator.\n"
                        + "• Apply clean Object-Oriented Programming and layered architecture (Model, Store, Service, UI).\n"
                        + "• Support full ride lifecycle, live fare calculation, FIFO queuing, filtering, sorting, and reports."));

        cardsGrid.add(createInfoCard("Technologies Used",
                "• Language: Java 17+ (Standard Edition)\n"
                        + "• GUI Framework: Java Swing & Java2D Graphics\n"
                        + "• Data Structures: Java Collection Framework (java.util)\n"
                        + "• Persistence: Local Java Serialization (ObjectOutputStream / ObjectInputStream)\n"
                        + "• Architecture: Layered MVC-style separation"));

        cardsGrid.add(createInfoCard("Java Collection Framework Usage",
                "• ArrayList<Ride>: Stores all rides for history, filtering, and reporting.\n"
                        + "• HashMap<String, Passenger>: O(1) lookup and storage of passengers by ID.\n"
                        + "• HashMap<String, Driver>: O(1) lookup of drivers and availability updates.\n"
                        + "• HashSet<String>: Enforces unique Ride IDs and prevents duplicates.\n"
                        + "• Queue<Ride> (LinkedList): Manages pending rides in strict FIFO order.\n"
                        + "• Comparator<Ride>: Sorts rides by fare, distance, and booking time."));

        cardsGrid.add(createInfoCard("OOP & Engineering Concepts",
                "• Encapsulation: Private model fields with getters/setters and service validation.\n"
                        + "• Abstraction: Abstract Person class and dedicated Service classes.\n"
                        + "• Inheritance: Passenger and Driver extend Person.\n"
                        + "• Polymorphism: Overridden Person methods, Comparator strategies, and custom Swing paintComponent.\n"
                        + "• Exception Handling: Custom BookingException, ValidationException, and InvalidRideStateException."));

        content.add(cardsGrid, BorderLayout.CENTER);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        add(scroll, BorderLayout.CENTER);
    }

    private Theme.RoundedPanel createInfoCard(String heading, String bodyText) {
        Theme.RoundedPanel card = new Theme.RoundedPanel(16);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JLabel title = new JLabel(heading);
        title.setFont(Theme.FONT_SECTION);
        title.setForeground(Theme.TEXT_PRIMARY);

        JTextArea area = new JTextArea(bodyText);
        area.setEditable(false);
        area.setOpaque(false);
        area.setFont(Theme.FONT_BODY);
        area.setForeground(Theme.TEXT_SECONDARY);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);

        card.add(title, BorderLayout.NORTH);
        card.add(area, BorderLayout.CENTER);
        return card;
    }
}
