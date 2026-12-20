package com.overmild.mugs.services;

import com.overmild.mugs.models.MugStats;
import com.overmild.mugs.models.entities.MugEntity;

public record MugWithStats(MugEntity mug, MugStats stats) {
}
