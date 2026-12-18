package com.quickq.service;

import com.quickq.entity.ServiceItem;

/**
 * Rule-based estimator for waiting time (plain rules that can be explained, no guessing).
 *
 * RULE 1  The FIRST customer in a service's queue gets the time the ADMIN set for that service
 *         (if the admin set none, 5 minutes is used).
 * RULE 2  Every NEXT customer gets = the PREVIOUS customer's time + 5 minutes.
 *         Example (admin set 10): 1st = 10, 2nd = 15, 3rd = 20, 4th = 25 ...
 * RULE 3  Risk: up to 10 min = Low, up to 25 min = Medium, more than 25 min = High.
 *
 * The estimate is recalculated every time a page loads, so it drops when people ahead are completed or absent.
 */
public final class WaitTimeEstimator {
    public static final int DEFAULT_MINUTES = 5;
    /** Added for every customer after the first. */
    public static final int STEP_MINUTES = 5;

    private WaitTimeEstimator() { }

    /** RULE 1: the time the admin set for the service. */
    public static int firstCustomerMinutes(ServiceItem s) {
        return s.getAverageTime() > 0 ? s.getAverageTime() : DEFAULT_MINUTES;
    }

    /** RULE 2: previous person's time + 5. */
    public static int next(int previousMinutes) {
        return previousMinutes + STEP_MINUTES;
    }

    /** Estimated minutes for the customer at this position (1 = first in line). */
    public static int forPosition(int position, ServiceItem s) {
        int minutes = firstCustomerMinutes(s);
        for (int i = 2; i <= position; i++) minutes = next(minutes);
        return minutes;
    }

    /** RULE 3 */
    public static String risk(int minutes) {
        return minutes <= 10 ? "Low" : minutes <= 25 ? "Medium" : "High";
    }

    /** A sentence that shows the customer HOW the number was reached. */
    public static String explain(int position, ServiceItem s) {
        int total = forPosition(position, s);
        if (position <= 1) return "First in line: " + total + " min (time set by the admin for " + s.getServiceName() + ").";
        return "Previous customer's time " + forPosition(position - 1, s) + " min + " + STEP_MINUTES + " min = " + total + " min.";
    }
}