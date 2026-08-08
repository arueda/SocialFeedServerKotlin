package com.socialfeedserver

// Validation failures use the standard `require`/IllegalArgumentException instead of a
// dedicated type, mapped to 400 in StatusPages.

class ConflictException(message: String) : Exception(message)

class UnauthorizedException : Exception()

class TooManyRequestsException : Exception()
