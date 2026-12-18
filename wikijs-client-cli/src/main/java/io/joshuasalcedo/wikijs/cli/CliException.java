package io.joshuasalcedo.wikijs.cli;

/** Something the user can fix. Only its message is shown. */
final class CliException extends RuntimeException {

    CliException(String message) {
        super(message);
    }
}
