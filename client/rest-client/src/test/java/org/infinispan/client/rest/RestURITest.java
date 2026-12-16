package org.infinispan.client.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.infinispan.client.rest.configuration.RestClientConfigurationProperties;
import org.junit.jupiter.api.Test;

/**
 * Verifies that credentials supplied in the URI are never exposed by {@link RestURI#toString()} or by the exception
 * messages thrown while parsing a URI.
 */
public class RestURITest {

   private static final String USERNAME = "admin";
   private static final String PASSWORD = "s3cret-Passw0rd";
   private static final String URI_WITH_CREDENTIALS = "http://" + USERNAME + ":" + PASSWORD + "@localhost:11222";

   @Test
   public void testToStringDoesNotExposeCredentials() {
      String s = RestURI.create(URI_WITH_CREDENTIALS).toString();

      assertFalse(s.contains(PASSWORD));
      assertFalse(s.contains(USERNAME));
      // Non-sensitive information is still rendered
      assertTrue(s.contains("localhost"));
      assertTrue(s.contains("11222"));
   }

   @Test
   public void testToStringDoesNotExposeCredentialProperties() {
      String uri = URI_WITH_CREDENTIALS + "?auth_password=" + PASSWORD + "&auth_username=" + USERNAME + "&socket_timeout=5000";
      String s = RestURI.create(uri).toString();

      assertFalse(s.contains(PASSWORD));
      assertFalse(s.contains(USERNAME));
      // Non-sensitive properties are still rendered
      assertTrue(s.contains("socket_timeout=5000"));
   }

   @Test
   public void testToStringToleratesNonStringKeys() {
      RestURI restURI = RestURI.create(URI_WITH_CREDENTIALS);
      // Properties is a Hashtable: callers may insert non-string keys via put()
      restURI.getProperties().put(new Object(), new Object());

      String s = restURI.toString();
      assertFalse(s.contains(PASSWORD));
   }

   @Test
   public void testInvalidPortDoesNotExposeCredentials() {
      IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
            () -> RestURI.create("http://" + USERNAME + ":" + PASSWORD + "@host1,host2:" + PASSWORD));

      assertFalse(e.getMessage().contains(PASSWORD));
      assertFalse(e.getMessage().contains(USERNAME));
   }

   @Test
   public void testUnsupportedSchemeDoesNotExposeCredentials() {
      IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
            () -> RestURI.create("ftp://" + USERNAME + ":" + PASSWORD + "@localhost:11222"));

      assertFalse(e.getMessage().contains(PASSWORD));
      assertFalse(e.getMessage().contains(USERNAME));
      assertTrue(e.getMessage().contains("ftp"));
   }

   @Test
   public void testMalformedUriDoesNotExposeCredentials() {
      IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
            () -> RestURI.create(URI_WITH_CREDENTIALS + "/path with spaces"));

      assertFalse(e.getMessage().contains(PASSWORD));
      assertFalse(e.getMessage().contains(USERNAME));
   }

   @Test
   public void testMalformedQueryParameterDoesNotExposeUri() {
      // Use a sensitive value as the malformed fragment: a bare token without '='
      IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
            () -> RestURI.create(URI_WITH_CREDENTIALS + "?" + PASSWORD));

      assertFalse(e.getMessage().contains(PASSWORD));
      assertFalse(e.getMessage().contains(USERNAME));
   }

   @Test
   public void testCredentialsAreStillParsed() {
      RestURI restURI = RestURI.create(URI_WITH_CREDENTIALS);

      assertEquals(USERNAME, restURI.getUsername());
      assertEquals(PASSWORD, restURI.getPassword());
      assertEquals(1, restURI.getAddresses().size());
      assertEquals("localhost", restURI.getAddresses().get(0).getHostString());
      assertEquals(11222, restURI.getAddresses().get(0).getPort());
   }

   @Test
   public void testCredentialPropertiesAreStillParsed() {
      RestURI restURI = RestURI.create(URI_WITH_CREDENTIALS + "?infinispan.rest.auth_password=" + PASSWORD);

      assertEquals(PASSWORD, restURI.getProperties()
            .getProperty(RestClientConfigurationProperties.ICR + "infinispan.rest.auth_password"));
   }
}
