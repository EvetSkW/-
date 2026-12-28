#version 150

void main() {
    int id = gl_VertexID % 6;
    float x, y;

    if (id == 0) { x = -1.0; y = -1.0; }
    else if (id == 1) { x = 1.0; y = -1.0; }
    else if (id == 2) { x = 1.0; y = 1.0; }
    else if (id == 3) { x = -1.0; y = -1.0; }
    else if (id == 4) { x = 1.0; y = 1.0; }
    else { x = -1.0; y = 1.0; }

    gl_Position = vec4(x, y, 0.0, 1.0);
}