package com.synastra.Clases.Bridge;

import com.synastra.Clases.Tank;
import java.awt.image.BufferedImage;

public interface ISkill {
    void apply(Tank tank);
    BufferedImage getImage();
}

