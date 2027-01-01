import React, { useEffect, useRef } from 'react';
import * as THREE from 'three';

function random(seed) {
  let value = seed;
  return () => {
    value = (value * 16807) % 2147483647;
    return (value - 1) / 2147483646;
  };
}

function foodTexture(seed, base) {
  const canvas = document.createElement('canvas');
  canvas.width = canvas.height = 128;
  const ctx = canvas.getContext('2d');
  const rand = random(seed);
  ctx.fillStyle = base;
  ctx.fillRect(0, 0, 128, 128);
  for (let i = 0; i < 14000; i++) {
    ctx.fillStyle = rand() > 0.5 ? 'rgba(255,220,160,0.12)' : 'rgba(65,24,5,0.12)';
    ctx.fillRect(rand() * 128, rand() * 128, rand() * 2 + 0.4, rand() * 2 + 0.4);
  }
  const texture = new THREE.CanvasTexture(canvas);
  texture.colorSpace = THREE.SRGBColorSpace;
  return texture;
}

function buildFood(kind, scene) {
  const rand = random(53);
  const root = new THREE.Group();
  scene.add(root);
  const sphereGeometry = new THREE.SphereGeometry(1, 24, 16);
  const material = (color, options = {}) => new THREE.MeshStandardMaterial({ color, roughness: 0.72, ...options });
  const mesh = (parent, geometry, mat, x = 0, y = 0, z = 0) => {
    const item = new THREE.Mesh(geometry, mat);
    item.position.set(x, y, z);
    item.castShadow = true;
    item.receiveShadow = true;
    parent.add(item);
    return item;
  };
  const sphere = (parent, mat, x, y, z, a, b, c) => {
    const item = mesh(parent, sphereGeometry, mat, x, y, z);
    item.scale.set(a, b, c);
    return item;
  };
  const cylinder = (parent, mat, radius, height, y, bottom = radius) =>
    mesh(parent, new THREE.CylinderGeometry(radius, bottom, height, 64), mat, 0, y);
  const plate = material('#f8e4c9', { roughness: 0.24 });
  cylinder(root, plate, 1.48, 0.09, -1.28, 1.40);
  const rim = mesh(root, new THREE.TorusGeometry(1.36, 0.055, 12, 80), plate, 0, -1.21);
  rim.rotation.x = Math.PI / 2;

  if (kind === 'burger') {
    const bun = material('#ffffff', { map: foodTexture(18, '#d78a30'), roughness: 0.48 });
    const patty = material('#ffffff', { map: foodTexture(26, '#65351f'), roughness: 0.95 });
    const lettuce = material('#69a634', { side: THREE.DoubleSide });
    const tomato = material('#d83b22', { roughness: 0.35 });
    const cheese = material('#ffbb24', { side: THREE.DoubleSide });
    const onion = material('#d1a7aa');
    sphere(root, bun, 0, -0.99, 0, 1.06, 0.22, 1.06);
    cylinder(root, patty, 0.98, 0.24, -0.68);
    const cheeseSheet = mesh(root, new THREE.BoxGeometry(1.69, 0.055, 1.69, 8, 1, 8), cheese, 0, -0.50);
    cheeseSheet.rotation.y = 0.45;
    const positions = [];
    const indices = [];
    for (let ring = 0; ring <= 5; ring++) {
      for (let i = 0; i <= 80; i++) {
        const angle = i / 80 * Math.PI * 2;
        const radius = ring / 5 * (1.06 + 0.06 * Math.sin(9 * angle));
        positions.push(radius * Math.cos(angle), -0.37 + ring / 5 * 0.075 * Math.sin(11 * angle), radius * Math.sin(angle));
        if (ring && i) {
          const n = ring * 81 + i;
          indices.push(n, n - 1, n - 82, n, n - 82, n - 81);
        }
      }
    }
    const leaf = new THREE.BufferGeometry();
    leaf.setAttribute('position', new THREE.Float32BufferAttribute(positions, 3));
    leaf.setIndex(indices);
    leaf.computeVertexNormals();
    mesh(root, leaf, lettuce);
    cylinder(root, tomato, 0.93, 0.13, -0.18);
    const onionRing = mesh(root, new THREE.TorusGeometry(0.69, 0.045, 12, 56), onion, 0, -0.065);
    onionRing.rotation.x = Math.PI / 2;
    const profile = [
      new THREE.Vector2(0.01, 0.01), new THREE.Vector2(0.90, 0.01),
      new THREE.Vector2(1.04, 0.10), new THREE.Vector2(1.06, 0.24),
      new THREE.Vector2(0.98, 0.48), new THREE.Vector2(0.78, 0.72),
      new THREE.Vector2(0.48, 0.88), new THREE.Vector2(0.01, 0.95)
    ];
    mesh(root, new THREE.LatheGeometry(profile, 80), bun, 0, 0.02);
    const sesame = material('#f6dca0');
    for (let i = 0; i < 52; i++) {
      const a = rand() * Math.PI * 2;
      const r = Math.sqrt(rand()) * 0.91;
      const y = 0.25 + 0.72 * Math.sqrt(Math.max(0, 1 - (r / 1.07) ** 2));
      const seed = sphere(root, sesame, Math.cos(a) * r, y + 0.015, Math.sin(a) * r, 0.053, 0.018, 0.024);
      seed.rotation.y = rand() * Math.PI;
    }
  } else if (kind === 'pizza') {
    const crust = material('#d99848', { map: foodTexture(5, '#e8a34d') });
    const sauce = material('#c74524');
    const mozzarella = material('#ffd785');
    cylinder(root, crust, 1.16, 0.18, -1.11);
    cylinder(root, sauce, 1.05, 0.045, -0.99);
    cylinder(root, mozzarella, 1.00, 0.045, -0.95);
    const edge = mesh(root, new THREE.TorusGeometry(1.09, 0.12, 12, 80), crust, 0, -1.00);
    edge.rotation.x = Math.PI / 2;
    const pepperoni = material('#a82b20');
    const basil = material('#3c873b');
    for (let i = 0; i < 16; i++) {
      const a = i * 2.4, r = Math.sqrt((i + 0.5) / 16) * 0.85;
      sphere(root, pepperoni, Math.cos(a) * r, -0.89, Math.sin(a) * r, 0.15, 0.035, 0.15);
    }
    for (let i = 0; i < 8; i++) {
      const a = i * 2.4, r = 0.32 + rand() * 0.6;
      const item = sphere(root, basil, Math.cos(a) * r, -0.84, Math.sin(a) * r, 0.09, 0.025, 0.16);
      item.rotation.y = a;
    }
  } else if (kind === 'bowl') {
    const bowl = material('#d07b51', { roughness: 0.3, side: THREE.DoubleSide });
    const points = [new THREE.Vector2(0.44, -1.18), new THREE.Vector2(0.56, -1.12),
      new THREE.Vector2(0.84, -0.92), new THREE.Vector2(1.09, -0.55), new THREE.Vector2(1.16, -0.37)];
    mesh(root, new THREE.LatheGeometry(points, 64), bowl);
    const lip = mesh(root, new THREE.TorusGeometry(1.14, 0.055, 12, 64), bowl, 0, -0.37);
    lip.rotation.x = Math.PI / 2;
    cylinder(root, material('#e9b96e'), 1.08, 0.12, -0.51);
    const greens = [material('#6f9e38'), material('#337b41'), material('#a4bd4d')];
    const carrot = material('#ef7931'), red = material('#c6442c'), grain = material('#f3c87c');
    for (let i = 0; i < 85; i++) {
      const a = i * 2.4, r = Math.sqrt(rand()) * 0.98;
      const mat = i % 5 === 0 ? red : i % 4 === 0 ? carrot : i % 3 === 0 ? grain : greens[i % 3];
      const piece = sphere(root, mat, Math.cos(a) * r, -0.36 + rand() * 0.12, Math.sin(a) * r,
        0.07 + rand() * 0.10, 0.05 + rand() * 0.07, 0.08 + rand() * 0.12);
      piece.rotation.y = a;
    }
  } else {
    const nori = material('#243c26'), rice = material('#f4e8d0'), salmon = material('#ed8058'), avocado = material('#88ad47');
    for (let i = 0; i < 6; i++) {
      const a = i * Math.PI / 3;
      const x = Math.cos(a) * 0.75, z = Math.sin(a) * 0.75;
      mesh(root, new THREE.CylinderGeometry(0.33, 0.33, 0.43, 32), nori, x, -0.97, z);
      mesh(root, new THREE.CylinderGeometry(0.27, 0.27, 0.035, 32), rice, x, -0.735, z);
      mesh(root, new THREE.CylinderGeometry(0.13, 0.13, 0.04, 24), salmon, x - 0.055, -0.71, z);
      sphere(root, avocado, x + 0.10, -0.68, z, 0.07, 0.035, 0.11);
    }
  }
  return root;
}

export default function FoodScene({ kind = 'burger', hero = false }) {
  const host = useRef(null);
  useEffect(() => {
    const element = host.current;
    let renderer;
    try {
      renderer = new THREE.WebGLRenderer({ alpha: true, antialias: true });
    } catch {
      element.classList.add('scene-fallback');
      return;
    }
    renderer.setPixelRatio(Math.min(window.devicePixelRatio, 1.7));
    renderer.outputColorSpace = THREE.SRGBColorSpace;
    renderer.toneMapping = THREE.ACESFilmicToneMapping;
    renderer.toneMappingExposure = 1.35;
    renderer.shadowMap.enabled = true;
    renderer.shadowMap.type = THREE.PCFSoftShadowMap;
    element.appendChild(renderer.domElement);
    const scene = new THREE.Scene();
    const camera = new THREE.OrthographicCamera(-3, 3, 2, -2, 0.1, 50);
    camera.position.set(4, 3.3, 6);
    camera.lookAt(0, hero ? -0.1 : -0.55, 0);
    scene.add(new THREE.HemisphereLight('#fff4df', '#b67d54', 2.3));
    const key = new THREE.DirectionalLight('#fff0d0', 3.2);
    key.position.set(2, 5, 3);
    key.castShadow = true;
    key.shadow.mapSize.set(1024, 1024);
    key.shadow.bias = -0.0003;
    key.shadow.normalBias = 0.02;
    key.shadow.camera.left = key.shadow.camera.bottom = -3;
    key.shadow.camera.right = key.shadow.camera.top = 3;
    scene.add(key);
    const fill = new THREE.DirectionalLight('#fff4ea', 1.3);
    fill.position.set(-4, 2, -3);
    scene.add(fill);
    const food = buildFood(kind, scene);
    const resize = () => {
      const width = element.clientWidth, height = element.clientHeight;
      if (!width || !height) return;
      const aspect = width / height;
      const view = hero ? 4.15 : 3.25;
      camera.left = -view * aspect / 2;
      camera.right = view * aspect / 2;
      camera.top = view / 2;
      camera.bottom = -view / 2;
      camera.updateProjectionMatrix();
      renderer.setSize(width, height);
      if (!hero) renderer.render(scene, camera);
    };
    const observer = new ResizeObserver(resize);
    observer.observe(element);
    resize();
    let visible = true;
    const intersection = new IntersectionObserver(entries => { visible = entries[0].isIntersecting; });
    intersection.observe(element);
    const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    let frame, start;
    const render = time => {
      if (!start) start = time;
      const t = (time - start) / 1000;
      if (visible) {
        food.rotation.y = hero ? (reduce ? 0 : Math.sin(t * 0.55) * 0.22) : 0.2;
        food.position.y = hero && !reduce ? Math.sin(t * 1.35) * 0.045 : 0;
        renderer.render(scene, camera);
      }
      if (hero) frame = requestAnimationFrame(render);
    };
    frame = requestAnimationFrame(render);
    return () => {
      cancelAnimationFrame(frame);
      observer.disconnect();
      intersection.disconnect();
      scene.traverse(item => {
        item.geometry?.dispose();
        if (item.material) {
          const mats = Array.isArray(item.material) ? item.material : [item.material];
          mats.forEach(mat => { mat.map?.dispose(); mat.dispose(); });
        }
      });
      key.shadow.map?.dispose();
      renderer.dispose();
      renderer.domElement.remove();
    };
  }, [kind, hero]);
  return <div ref={host} className={`food-scene ${hero ? 'hero-scene' : ''}`} aria-hidden="true" />;
}
