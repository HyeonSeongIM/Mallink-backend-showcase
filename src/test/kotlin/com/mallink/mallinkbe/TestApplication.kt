package com.mallink.mallinkbe

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.context.annotation.PropertySource

// showcase 앱 클래스는 com.hyeon.lim 패키지라, Mallink-be에서 옮긴 @DataJpaTest가 찾을 설정 클래스
@SpringBootApplication
@PropertySource("classpath:mallinkbe/test.properties")
class TestApplication
