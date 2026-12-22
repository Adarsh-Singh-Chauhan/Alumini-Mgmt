package org.institute.alumni.service;

/** Something that can deliver a sign-in code to a mobile number. */
public interface CodeSender {

    /** True when a service is connected and codes really reach phones. */
    boolean isOn();

    /**
     * Sends the code to the number (stored form, such as +919876543210).
     * Returns false when the service refused it or could not be reached.
     */
    boolean sendCode(String mobile, String code);
}
