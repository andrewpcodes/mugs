package com.overmild.mugs.services

import spock.lang.Specification

class OwnerServiceSpec extends Specification {

    def "the default display name is the name part of the email"() {
        expect:
        OwnerService.defaultDisplayName(email) == expected

        where:
        email                    || expected
        "andrew@example.com"     || "andrew"
        null                     || "Mug owner"
        ""                       || "Mug owner"
        "@example.com"           || "Mug owner"
        "a" * 60 + "@example.com" || "a" * 50
    }
}
