package com.bunary.vocab.wordset.service;

public interface IWordSetStatService {
    void increaseView(Long wordsetId);

    void increaseStudy(Long wordsetId);
}
