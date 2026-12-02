package com.nick22985.forensics.api;

import com.nick22985.forensics.api.query.QueryStatus;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record RatioResult(RatioPeriod period, RatioTally tally, QueryStatus status) {
}
