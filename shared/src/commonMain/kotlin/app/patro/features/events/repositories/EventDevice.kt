package app.patro.features.events.repositories

import app.patro.features.events.domain.interfaces.EventDeviceInterface

expect fun provideEventDevice(): EventDeviceInterface
