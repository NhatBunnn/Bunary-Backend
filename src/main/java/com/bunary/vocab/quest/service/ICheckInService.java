package com.bunary.vocab.quest.service;

import com.bunary.vocab.quest.dto.response.CheckInOverviewResDTO;

public interface ICheckInService {

    CheckInOverviewResDTO getCheckInOverview();

    CheckInOverviewResDTO checkInToday();
}

