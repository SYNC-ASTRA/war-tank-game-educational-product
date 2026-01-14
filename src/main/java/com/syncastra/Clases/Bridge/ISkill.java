package com.syncastra.Clases.Bridge;

import com.syncastra.Clases.Tank;
import java.awt.image.BufferedImage;

public interface ISkill {
    void apply(Tank tank);
    BufferedImage getImage();
}

